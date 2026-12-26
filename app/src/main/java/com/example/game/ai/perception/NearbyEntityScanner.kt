package com.example.game.ai.perception

import com.example.game.entities.WormEntity
import com.example.game.money.MoneyPickup
import com.example.game.money.MoneySpawnManager
import kotlin.math.hypot

/**
 * Lightweight description of a collectible visible inside an NPC's bounded awareness radius.
 */
data class PerceivedPickup(
    var pickupId: Long = -1L,
    var x: Float = 0f,
    var y: Float = 0f,
    var cashValue: Long = 0L,
    var growthValue: Float = 0f,
    var isDroppedLoot: Boolean = false,
    var distance: Float = 0f,
)

/**
 * Lightweight description of an opponent worm detected within an NPC's bounded awareness radius.
 */
data class PerceivedOpponent(
    var worm: WormEntity? = null,
    var ownerId: Long = -1L,
    var headDistance: Float = Float.MAX_VALUE,
    var nearestBodyDistance: Float = Float.MAX_VALUE,
    var nearestBodyX: Float = 0f,
    var nearestBodyY: Float = 0f,
    var opponentWeight: Long = 100L,
    var approachingRate: Float = 0f,
)

/**
 * Bounded local perception buffer enforcing fair limited vision:
 * NPCs only scan pickups and opponents within their configured [awarenessRadius].
 */
class PerceivedEnvironment(
    maxVisiblePickups: Int = 40,
    maxVisibleOpponents: Int = 12,
) {
    val pickups: Array<PerceivedPickup> = Array(maxVisiblePickups) { PerceivedPickup() }
    var pickupCount: Int = 0
        internal set

    val opponents: Array<PerceivedOpponent> = Array(maxVisibleOpponents) { PerceivedOpponent() }
    var opponentCount: Int = 0
        internal set

    var awarenessRadius: Float = 860f
        internal set

    fun clear(radius: Float) {
        pickupCount = 0
        opponentCount = 0
        awarenessRadius = radius
    }
}

/**
 * Performs spatially partitioned pickup scans (via [MoneySpawnManager.regionManager])
 * and bounded opponent head/segment scans within [awarenessRadius].
 */
class NearbyEntityScanner {

    fun scanEnvironment(
        selfWorm: WormEntity,
        allWorms: List<WormEntity>,
        spawnManager: MoneySpawnManager,
        awarenessRadius: Float,
        outEnv: PerceivedEnvironment,
    ) {
        outEnv.clear(awarenessRadius)
        val selfX = selfWorm.headX
        val selfY = selfWorm.headY
        val radiusSq = awarenessRadius * awarenessRadius

        // 1. Spatially partitioned scan for visible money & dropped loot within awarenessRadius
        spawnManager.regionManager.forEachSlotInBounds(
            minX = selfX - awarenessRadius,
            minY = selfY - awarenessRadius,
            maxX = selfX + awarenessRadius,
            maxY = selfY + awarenessRadius,
        ) { slot ->
            val pickup: MoneyPickup = spawnManager.getPickupAtSlot(slot)
            if (!pickup.active || pickup.collected) return@forEachSlotInBounds
            val dx = pickup.x - selfX
            val dy = pickup.y - selfY
            val distSq = dx * dx + dy * dy
            if (distSq > radiusSq) return@forEachSlotInBounds

            val dist = hypot(dx, dy)
            val isDropped = !pickup.isPermanentWorldSlot
            insertPickupCandidate(outEnv, pickup, dist, isDropped)
        }

        // 2. Bounded scan of other alive worms within awarenessRadius (never full-map omniscience)
        val maxBodyScanRange = awarenessRadius + 160f
        for (i in allWorms.indices) {
            val other = allWorms[i]
            if (!other.isAlive || other.ownerId == selfWorm.ownerId) continue

            val headDx = other.headX - selfX
            val headDy = other.headY - selfY
            val headDist = hypot(headDx, headDy)

            var nearestBodyDist = Float.MAX_VALUE
            var nearestBodyX = other.headX
            var nearestBodyY = other.headY

            // Fast bounding-reject using max worm length before sampling segments
            val maxPossibleBodyReach = other.segmentCount * other.segmentSpacing + 80f
            if (headDist <= maxBodyScanRange + maxPossibleBodyReach) {
                val stride = if (other.segmentCount > 45) 2 else 1
                var idx = 0
                while (idx < other.segmentCount) {
                    val sx = other.segmentX[idx]
                    val sy = other.segmentY[idx]
                    val segDist = hypot(sx - selfX, sy - selfY)
                    if (segDist < nearestBodyDist) {
                        nearestBodyDist = segDist
                        nearestBodyX = sx
                        nearestBodyY = sy
                    }
                    idx += stride
                }
            }

            if (headDist <= awarenessRadius || nearestBodyDist <= awarenessRadius) {
                if (outEnv.opponentCount < outEnv.opponents.size) {
                    val opp = outEnv.opponents[outEnv.opponentCount++]
                    opp.worm = other
                    opp.ownerId = other.ownerId
                    opp.headDistance = headDist
                    opp.nearestBodyDistance = nearestBodyDist
                    opp.nearestBodyX = nearestBodyX
                    opp.nearestBodyY = nearestBodyY
                    opp.opponentWeight = other.weight

                    // Positive approachingRate = opponent head moving closer to self head
                    opp.approachingRate = if (headDist > 1f) {
                        val relVx = kotlin.math.cos(other.headingRadians) * other.speed -
                            kotlin.math.cos(selfWorm.headingRadians) * selfWorm.speed
                        val relVy = kotlin.math.sin(other.headingRadians) * other.speed -
                            kotlin.math.sin(selfWorm.headingRadians) * selfWorm.speed
                        -(headDx * relVx + headDy * relVy) / headDist
                    } else {
                        0f
                    }
                }
            }
        }
    }

    private fun insertPickupCandidate(
        env: PerceivedEnvironment,
        pickup: MoneyPickup,
        distance: Float,
        isDropped: Boolean,
    ) {
        val score = (pickup.definition.cashValue.toFloat() * if (isDropped) 1.75f else 1f) /
            (distance + 90f)
        if (env.pickupCount < env.pickups.size) {
            val slot = env.pickups[env.pickupCount++]
            slot.pickupId = pickup.id
            slot.x = pickup.x
            slot.y = pickup.y
            slot.cashValue = pickup.definition.cashValue
            slot.growthValue = pickup.definition.growthValue
            slot.isDroppedLoot = isDropped
            slot.distance = distance
            return
        }

        // Keep top-scoring visible candidates when buffer is full
        var worstIdx = -1
        var worstScore = score
        for (i in 0 until env.pickupCount) {
            val p = env.pickups[i]
            val pScore = (p.cashValue.toFloat() * if (p.isDroppedLoot) 1.75f else 1f) /
                (p.distance + 90f)
            if (pScore < worstScore) {
                worstScore = pScore
                worstIdx = i
            }
        }
        if (worstIdx >= 0) {
            val slot = env.pickups[worstIdx]
            slot.pickupId = pickup.id
            slot.x = pickup.x
            slot.y = pickup.y
            slot.cashValue = pickup.definition.cashValue
            slot.growthValue = pickup.definition.growthValue
            slot.isDroppedLoot = isDropped
            slot.distance = distance
        }
    }
}
