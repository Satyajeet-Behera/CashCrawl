package com.example.game.ai.steering

import com.example.game.ai.perception.PerceivedEnvironment
import com.example.game.core.GameConstants
import com.example.game.entities.NPCWormEntity
import com.example.game.world.WorldRegionManager
import kotlin.math.hypot

/**
 * Selects independent, sector-distributed exploration waypoints so NPCs roam across
 * the 8,000 x 8,000 world without circling endlessly or sharing identical routes.
 */
class WaypointNavigator {

    fun ensureWaypointAndGetTarget(
        npc: NPCWormEntity,
        env: PerceivedEnvironment,
        regionManager: WorldRegionManager,
        worldWidth: Float = GameConstants.WORLD_WIDTH,
        worldHeight: Float = GameConstants.WORLD_HEIGHT,
        boundaryInset: Float = GameConstants.BOUNDARY_COLLISION_INSET,
        preferUnoccupiedRegions: Boolean = false,
    ): Pair<Float, Float> {
        val state = npc.aiState
        val worm = npc.worm
        val distToWaypoint = hypot(state.waypointX - worm.headX, state.waypointY - worm.headY)

        val needsNewWaypoint = !state.hasWaypoint ||
            distToWaypoint < 220f ||
            state.waypointTimerSeconds <= 0f

        if (needsNewWaypoint) {
            pickNewWaypoint(
                npc = npc,
                env = env,
                regionManager = regionManager,
                worldWidth = worldWidth,
                worldHeight = worldHeight,
                boundaryInset = boundaryInset,
                preferUnoccupiedRegions = preferUnoccupiedRegions,
            )
        }

        return state.waypointX to state.waypointY
    }

    fun pickNewWaypoint(
        npc: NPCWormEntity,
        env: PerceivedEnvironment,
        regionManager: WorldRegionManager,
        worldWidth: Float,
        worldHeight: Float,
        boundaryInset: Float,
        preferUnoccupiedRegions: Boolean,
    ) {
        val state = npc.aiState
        val safeMargin = (boundaryInset + npc.worm.headRadius + 380f).coerceAtMost(worldWidth * 0.25f)
        val regionCount = regionManager.regionCount.coerceAtLeast(1)

        var chosenRegion = state.rng.nextInt(regionCount)
        var bestScore = Float.NEGATIVE_INFINITY

        val candidateTrials = if (preferUnoccupiedRegions) 6 else 4
        repeat(candidateTrials) {
            val candRegion = state.rng.nextInt(regionCount)
            if (candRegion == state.currentTargetRegion && regionCount > 1) return@repeat

            val cx = ((regionManager.regionLeft(candRegion) + regionManager.regionRight(candRegion)) * 0.5f)
                .coerceIn(safeMargin, worldWidth - safeMargin)
            val cy = ((regionManager.regionTop(candRegion) + regionManager.regionBottom(candRegion)) * 0.5f)
                .coerceIn(safeMargin, worldHeight - safeMargin)

            val distFromSelf = hypot(cx - npc.worm.headX, cy - npc.worm.headY)
            // Prefer medium-to-far sectors rather than hopping 50 units beside self
            var score = (distFromSelf / 1800f).coerceIn(0f, 1.5f)
            if (distFromSelf < 700f) score -= 0.7f

            if (preferUnoccupiedRegions) {
                var oppPenalty = 0f
                for (i in 0 until env.opponentCount) {
                    val opp = env.opponents[i].worm ?: continue
                    val oppDist = hypot(opp.headX - cx, opp.headY - cy)
                    if (oppDist < 1200f) {
                        oppPenalty += (1200f - oppDist) / 1200f
                    }
                }
                score -= oppPenalty * 1.1f
            }

            // Include small seeded variance so each NPC breaks ties uniquely
            score += state.rng.nextFloat() * 0.55f
            if (score > bestScore) {
                bestScore = score
                chosenRegion = candRegion
            }
        }

        val rLeft = regionManager.regionLeft(chosenRegion).coerceAtLeast(safeMargin)
        val rTop = regionManager.regionTop(chosenRegion).coerceAtLeast(safeMargin)
        val rRight = regionManager.regionRight(chosenRegion).coerceAtMost(worldWidth - safeMargin)
        val rBottom = regionManager.regionBottom(chosenRegion).coerceAtMost(worldHeight - safeMargin)

        val spanX = (rRight - rLeft).coerceAtLeast(20f)
        val spanY = (rBottom - rTop).coerceAtLeast(20f)

        state.waypointX = (rLeft + state.rng.nextFloat() * spanX).coerceIn(safeMargin, worldWidth - safeMargin)
        state.waypointY = (rTop + state.rng.nextFloat() * spanY).coerceIn(safeMargin, worldHeight - safeMargin)
        state.currentTargetRegion = chosenRegion
        state.hasWaypoint = true
        state.waypointTimerSeconds = 4.8f + state.rng.nextFloat() * 4.5f
    }
}
