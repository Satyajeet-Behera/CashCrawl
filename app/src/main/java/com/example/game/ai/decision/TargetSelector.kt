package com.example.game.ai.decision

import com.example.game.ai.NPCDifficulty
import com.example.game.ai.NPCPersonality
import com.example.game.ai.perception.PerceivedEnvironment
import com.example.game.ai.perception.PerceivedOpponent
import com.example.game.ai.perception.PerceivedPickup
import com.example.game.core.GameConstants
import com.example.game.entities.NPCWormEntity
import com.example.game.entities.WormEntity
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class SelectedPickupTarget(
    var found: Boolean = false,
    var pickupId: Long = -1L,
    var x: Float = 0f,
    var y: Float = 0f,
    var cashValue: Long = 0L,
    var isDroppedLoot: Boolean = false,
    var desirabilityScore: Float = 0f,
    var dangerNearPickup: Float = 0f,
) {
    fun clear() {
        found = false
        pickupId = -1L
        x = 0f
        y = 0f
        cashValue = 0L
        isDroppedLoot = false
        desirabilityScore = 0f
        dangerNearPickup = 0f
    }
}

data class SelectedOpponentTarget(
    var found: Boolean = false,
    var ownerId: Long = -1L,
    var interceptX: Float = 0f,
    var interceptY: Float = 0f,
    var trapX: Float = 0f,
    var trapY: Float = 0f,
    var opportunityScore: Float = 0f,
    var shouldBoostForIntercept: Boolean = false,
) {
    fun clear() {
        found = false
        ownerId = -1L
        interceptX = 0f
        interceptY = 0f
        trapX = 0f
        trapY = 0f
        opportunityScore = 0f
        shouldBoostForIntercept = false
    }
}

/**
 * Computes strategic target desirability scores for cash pickups and nearby opponent interception/trapping.
 * Never picks blindly by closest distance: evaluates pickup denomination, dropped-loot priority,
 * local danger, worm weight, travel time, and angle turn cost.
 */
class TargetSelector {

    fun selectBestPickup(
        npc: NPCWormEntity,
        env: PerceivedEnvironment,
        worldWidth: Float,
        worldHeight: Float,
        boundaryInset: Float,
        outTarget: SelectedPickupTarget,
    ) {
        outTarget.clear()
        val selfWorm = npc.worm
        val traits = npc.personality.traits
        val speed = selfWorm.speed.coerceAtLeast(180f)
        val safeEdgeMargin = boundaryInset + selfWorm.headRadius + 75f

        var bestScore = Float.NEGATIVE_INFINITY
        var bestPickup: PerceivedPickup? = null
        var bestLocalDanger = 0f

        for (i in 0 until env.pickupCount) {
            val pickup = env.pickups[i]
            val distToPickup = pickup.distance.coerceAtLeast(18f)

            // Reject collectibles dangerously tight against world boundary
            if (pickup.x < safeEdgeMargin || pickup.x > worldWidth - safeEdgeMargin ||
                pickup.y < safeEdgeMargin || pickup.y > worldHeight - safeEdgeMargin
            ) {
                continue
            }

            // Travel time + smooth turn cost
            val desiredAngle = atan2(pickup.y - selfWorm.headY, pickup.x - selfWorm.headX)
            val turnDelta = abs(WormEntity.shortestSignedAngleDelta(selfWorm.headingRadians, desiredAngle))
            val turnPenaltySec = turnDelta / selfWorm.maxTurnRateRadPerSec.coerceAtLeast(1.5f)
            val travelTimeSec = distToPickup / speed + turnPenaltySec * 0.65f

            // Local opponent hazard near pickup
            var localDanger = 0f
            for (j in 0 until env.opponentCount) {
                val opp = env.opponents[j]
                val oppWorm = opp.worm ?: continue
                val oppHeadDistToPickup = hypot(oppWorm.headX - pickup.x, oppWorm.headY - pickup.y)
                val oppBodyDistToPickup = hypot(opp.nearestBodyX - pickup.x, opp.nearestBodyY - pickup.y)
                val minOppDist = minOf(oppHeadDistToPickup, oppBodyDistToPickup)
                if (minOppDist < 260f) {
                    val weightAdvantage = (oppWorm.weight.toFloat() / selfWorm.weight.coerceAtLeast(40L).toFloat())
                        .coerceIn(0.6f, 2.2f)
                    localDanger += ((260f - minOppDist) / 260f) * weightAdvantage
                }
            }

            // Value weighting (high-value banknotes/bags/bars + dropped loot affinity)
            val baseValueFactor = kotlin.math.sqrt(pickup.cashValue.toFloat().coerceAtLeast(1f))
            val highValueBonus = if (pickup.cashValue >= 15L) {
                1f + (traits.highValueBias - 0.85f).coerceAtLeast(0f) * 0.7f
            } else {
                1f
            }
            val lootMultiplier = if (pickup.isDroppedLoot) traits.droppedLootAffinity else 1f
            val sizeNeedScale = if (selfWorm.weight < 180L) 1.15f else 0.95f

            val rawReward = baseValueFactor * highValueBonus * lootMultiplier * traits.cashPriority * sizeNeedScale
            val dangerPenalty = localDanger * (1.35f - traits.riskTolerance) * 2.1f
            val persistenceBonus = if (pickup.pickupId == npc.aiState.targetPickupId) 0.45f else 0f

            val desirability = (rawReward / (0.35f + travelTimeSec)) - dangerPenalty + persistenceBonus
            if (desirability > bestScore) {
                bestScore = desirability
                bestPickup = pickup
                bestLocalDanger = localDanger
            }
        }

        if (bestPickup != null && bestScore > 0.1f) {
            outTarget.found = true
            outTarget.pickupId = bestPickup.pickupId
            outTarget.x = bestPickup.x
            outTarget.y = bestPickup.y
            outTarget.cashValue = bestPickup.cashValue
            outTarget.isDroppedLoot = bestPickup.isDroppedLoot
            outTarget.desirabilityScore = bestScore
            outTarget.dangerNearPickup = bestLocalDanger
        }
    }

    fun selectBestOpponentTarget(
        npc: NPCWormEntity,
        env: PerceivedEnvironment,
        worldWidth: Float,
        worldHeight: Float,
        boundaryInset: Float,
        outTarget: SelectedOpponentTarget,
    ) {
        outTarget.clear()
        val selfWorm = npc.worm
        val traits = npc.personality.traits
        val difficulty = npc.difficulty
        if (traits.aggressionWeight < 0.25f && traits.trapperBias < 0.25f) return
        if (selfWorm.weight < GameConstants.MIN_WORM_WEIGHT_FOR_BOOST + 12L) return

        var bestScore = 0.22f
        var bestOpp: PerceivedOpponent? = null
        var bestInterceptX = 0f
        var bestInterceptY = 0f
        var bestTrapX = 0f
        var bestTrapY = 0f
        var bestBoost = false

        val horizon = difficulty.predictionHorizonSeconds
        val safeEdge = boundaryInset + selfWorm.headRadius + 150f

        for (i in 0 until env.opponentCount) {
            val opp = env.opponents[i]
            val oppWorm = opp.worm ?: continue
            if (!oppWorm.isAlive) continue
            if (opp.headDistance < 95f || opp.headDistance > env.awarenessRadius * 0.92f) continue

            // Check relative size constraint (aggressors/trappers don't recklessly suicide into giants)
            val weightRatio = selfWorm.weight.toFloat() / oppWorm.weight.coerceAtLeast(40L).toFloat()
            if (weightRatio < traits.minAttackWeightRatio && npc.personality != NPCPersonality.TRAPPER) {
                continue
            }

            // Predict opponent's future head position & lateral cut-off point
            val leadTime = (opp.headDistance / selfWorm.speed.coerceAtLeast(240f))
                .coerceIn(0.22f, horizon + 0.35f) * difficulty.attackPrecision
            val oppVx = cos(oppWorm.headingRadians) * oppWorm.speed
            val oppVy = sin(oppWorm.headingRadians) * oppWorm.speed
            val predictedX = (oppWorm.headX + oppVx * leadTime).coerceIn(safeEdge, worldWidth - safeEdge)
            val predictedY = (oppWorm.headY + oppVy * leadTime).coerceIn(safeEdge, worldHeight - safeEdge)

            // Side-cut lateral offset perpendicular to opponent's heading so our body sweeps across their nose
            val perpAngle = oppWorm.headingRadians + (PI.toFloat() * 0.5f) * npc.aiState.preferredFlankSign
            val lateralOffset = (selfWorm.headRadius + oppWorm.headRadius + 55f)
            val interceptX = (predictedX + cos(oppWorm.headingRadians) * 95f + cos(perpAngle) * lateralOffset * 0.35f)
                .coerceIn(safeEdge, worldWidth - safeEdge)
            val interceptY = (predictedY + sin(oppWorm.headingRadians) * 95f + sin(perpAngle) * lateralOffset * 0.35f)
                .coerceIn(safeEdge, worldHeight - safeEdge)

            // Curved trapper point aiming farther ahead and sweeping around the target's escape flank
            val trapX = (predictedX + cos(oppWorm.headingRadians) * 145f + cos(perpAngle) * (lateralOffset + 90f))
                .coerceIn(safeEdge, worldWidth - safeEdge)
            val trapY = (predictedY + sin(oppWorm.headingRadians) * 145f + sin(perpAngle) * (lateralOffset + 90f))
                .coerceIn(safeEdge, worldHeight - safeEdge)

            // Do not chase an opponent dangerously close to arena perimeter
            val dWall = minOf(
                minOf(interceptX - boundaryInset, worldWidth - boundaryInset - interceptX),
                minOf(interceptY - boundaryInset, worldHeight - boundaryInset - interceptY),
            )
            if (dWall < 140f) continue

            // Score target: prefer parallel/angled targets rather than dead head-on collisions
            val angleToOpp = atan2(oppWorm.headY - selfWorm.headY, oppWorm.headX - selfWorm.headX)
            val headOnAlignment = abs(WormEntity.shortestSignedAngleDelta(oppWorm.headingRadians, angleToOpp + PI.toFloat()))
            val headOnPenalty = if (headOnAlignment < 0.38f && opp.headDistance < 260f) 0.45f else 0f

            val distScore = (1f - (opp.headDistance / env.awarenessRadius)).coerceIn(0f, 1f)
            val sizeBonus = (weightRatio * 0.35f).coerceIn(0.15f, 0.75f)
            val vulnerabilityBonus = if (oppWorm.isBoosting || opp.nearestBodyDistance > 160f) 0.18f else 0f
            val persistenceBonus = if (opp.ownerId == npc.aiState.targetOpponentId) 0.15f else 0f

            val score = (distScore * 0.85f + sizeBonus + vulnerabilityBonus + persistenceBonus - headOnPenalty) *
                maxOf(traits.aggressionWeight, traits.trapperBias)

            if (score > bestScore) {
                bestScore = score
                bestOpp = opp
                bestInterceptX = interceptX
                bestInterceptY = interceptY
                bestTrapX = trapX
                bestTrapY = trapY
                bestBoost = difficulty != NPCDifficulty.EASY &&
                    opp.headDistance in 150f..440f &&
                    score > 0.72f
            }
        }

        if (bestOpp != null) {
            outTarget.found = true
            outTarget.ownerId = bestOpp.ownerId
            outTarget.interceptX = bestInterceptX
            outTarget.interceptY = bestInterceptY
            outTarget.trapX = bestTrapX
            outTarget.trapY = bestTrapY
            outTarget.opportunityScore = bestScore
            outTarget.shouldBoostForIntercept = bestBoost
        }
    }
}
