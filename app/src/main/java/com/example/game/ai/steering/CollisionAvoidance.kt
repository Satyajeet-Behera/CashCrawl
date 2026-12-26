package com.example.game.ai.steering

import com.example.game.ai.perception.PerceivedEnvironment
import com.example.game.core.GameConstants
import com.example.game.entities.NPCWormEntity
import com.example.game.entities.WormEntity
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Performs predictive short-horizon trajectory sampling across candidate steering angles
 * to steer around opponent bodies, opponent heads, and tight boundary dead-ends before collisions happen.
 */
class CollisionAvoidance(
    private val boundaryAvoidance: BoundaryAvoidance = BoundaryAvoidance(),
) {
    // Symmetric candidate angle offsets (radians) from desired heading: 0, +-20, +-45, +-75, +-110, +-145 deg
    private val candidateOffsets = floatArrayOf(
        0f,
        0.35f,
        -0.35f,
        0.78f,
        -0.78f,
        1.30f,
        -1.30f,
        1.92f,
        -1.92f,
        2.53f,
        -2.53f,
    )

    fun chooseSafeHeading(
        npc: NPCWormEntity,
        desiredHeadingRadians: Float,
        env: PerceivedEnvironment,
        worldWidth: Float = GameConstants.WORLD_WIDTH,
        worldHeight: Float = GameConstants.WORLD_HEIGHT,
        boundaryInset: Float = GameConstants.BOUNDARY_COLLISION_INSET,
    ): Float {
        if (env.opponentCount == 0) {
            return boundaryAvoidance.computeSafeInwardHeading(
                worm = npc.worm,
                desiredHeadingRadians = desiredHeadingRadians,
                worldWidth = worldWidth,
                worldHeight = worldHeight,
                boundaryInset = boundaryInset,
            )
        }

        val selfWorm = npc.worm
        val difficulty = npc.difficulty
        val lookaheadTime = difficulty.predictionHorizonSeconds.coerceIn(0.25f, 0.90f)
        val lookaheadDistance = (selfWorm.speed.coerceAtLeast(240f) * lookaheadTime).coerceIn(130f, 380f)
        val flankBiasSign = npc.aiState.preferredFlankSign

        var bestHeading = desiredHeadingRadians
        var bestScore = Float.NEGATIVE_INFINITY

        for (i in candidateOffsets.indices) {
            // Apply subtle flank preference order on equal-distance angles so NPCs don't hesitate left/right
            val offset = candidateOffsets[i] * flankBiasSign
            val candidateAngle = WormEntity.normalizeAngle(desiredHeadingRadians + offset)

            val clearanceScore = evaluateHeadingClearance(
                selfWorm = selfWorm,
                candidateAngle = candidateAngle,
                lookaheadDistance = lookaheadDistance,
                lookaheadTime = lookaheadTime,
                env = env,
                worldWidth = worldWidth,
                worldHeight = worldHeight,
                boundaryInset = boundaryInset,
            )

            val desiredAlignmentPenalty = abs(offset) * (0.28f + (1f - difficulty.evasionSkill) * 0.22f)
            val turnAlignmentPenalty = abs(WormEntity.shortestSignedAngleDelta(selfWorm.headingRadians, candidateAngle)) * 0.14f
            val totalScore = clearanceScore * difficulty.evasionSkill - desiredAlignmentPenalty - turnAlignmentPenalty

            if (totalScore > bestScore) {
                bestScore = totalScore
                bestHeading = candidateAngle
            }
        }

        return boundaryAvoidance.computeSafeInwardHeading(
            worm = selfWorm,
            desiredHeadingRadians = bestHeading,
            worldWidth = worldWidth,
            worldHeight = worldHeight,
            boundaryInset = boundaryInset,
        )
    }

    private fun evaluateHeadingClearance(
        selfWorm: WormEntity,
        candidateAngle: Float,
        lookaheadDistance: Float,
        lookaheadTime: Float,
        env: PerceivedEnvironment,
        worldWidth: Float,
        worldHeight: Float,
        boundaryInset: Float,
    ): Float {
        val dirX = cos(candidateAngle)
        val dirY = sin(candidateAngle)

        // Probe near, mid, and far trajectory points along candidateAngle
        var minClearanceRatio = 1.6f
        val fractions = floatArrayOf(0.35f, 0.70f, 1.0f)

        for (fIdx in fractions.indices) {
            val f = fractions[fIdx]
            val probeDist = lookaheadDistance * f
            val probeX = selfWorm.headX + dirX * probeDist
            val probeY = selfWorm.headY + dirY * probeDist
            val timeAtProbe = lookaheadTime * f

            // Check boundary safety at probe
            if (!boundaryAvoidance.isFuturePositionSafeFromBoundary(
                    worldX = probeX,
                    worldY = probeY,
                    safetyMargin = selfWorm.headRadius + 95f,
                    worldWidth = worldWidth,
                    worldHeight = worldHeight,
                    boundaryInset = boundaryInset,
                )
            ) {
                minClearanceRatio = minOf(minClearanceRatio, -1.2f * (1.2f - f * 0.4f))
                continue
            }

            // Check predicted opponent heads and nearby body segments
            for (oIdx in 0 until env.opponentCount) {
                val oppWorm = env.opponents[oIdx].worm ?: continue
                if (!oppWorm.isAlive) continue

                val predHeadX = oppWorm.headX + cos(oppWorm.headingRadians) * oppWorm.speed * timeAtProbe
                val predHeadY = oppWorm.headY + sin(oppWorm.headingRadians) * oppWorm.speed * timeAtProbe
                val headDangerRadius = selfWorm.headRadius + oppWorm.headRadius + 78f
                val headDist = hypot(probeX - predHeadX, probeY - predHeadY)
                if (headDist < headDangerRadius) {
                    val ratio = (headDist / headDangerRadius) - 1.15f
                    minClearanceRatio = minOf(minClearanceRatio, ratio)
                }

                // Sample opponent body segments if head or nearest segment is within reach
                val oppNearest = env.opponents[oIdx].nearestBodyDistance
                if (oppNearest <= lookaheadDistance + 220f) {
                    val stride = if (oppWorm.segmentCount > 36) 2 else 1
                    var segIdx = 0
                    while (segIdx < oppWorm.segmentCount) {
                        val sx = oppWorm.segmentX[segIdx]
                        val sy = oppWorm.segmentY[segIdx]
                        val segDangerRadius = selfWorm.headRadius + oppWorm.segmentRadius + 58f
                        val segDist = hypot(probeX - sx, probeY - sy)
                        if (segDist < segDangerRadius) {
                            val ratio = (segDist / segDangerRadius) - 1.25f
                            minClearanceRatio = minOf(minClearanceRatio, ratio)
                        }
                        segIdx += stride
                    }
                }
            }
        }

        return minClearanceRatio
    }
}
