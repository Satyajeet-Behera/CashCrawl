package com.example.game.ai.perception

import com.example.game.ai.NPCState
import com.example.game.core.GameConstants
import com.example.game.entities.WormEntity
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Summarizes immediate spatial hazards around an NPC worm (boundary proximity, obstacle pressure,
 * strongest threat source, available open space, and suggested escape direction).
 */
class ThreatAssessment {
    var boundaryDanger: Float = 0f
    var opponentDanger: Float = 0f
    var overallDanger: Float = 0f
    var distanceToNearestBoundary: Float = GameConstants.WORLD_WIDTH
    var nearestThreatX: Float = 0f
    var nearestThreatY: Float = 0f
    var hasActiveThreat: Boolean = false
    var suggestedEscapeHeading: Float = 0f
    var availableOpenSpaceRatio: Float = 1f
    var immediateCollisionImminent: Boolean = false

    fun reset() {
        boundaryDanger = 0f
        opponentDanger = 0f
        overallDanger = 0f
        distanceToNearestBoundary = GameConstants.WORLD_WIDTH
        nearestThreatX = 0f
        nearestThreatY = 0f
        hasActiveThreat = false
        suggestedEscapeHeading = 0f
        availableOpenSpaceRatio = 1f
        immediateCollisionImminent = false
    }
}

/**
 * Evaluates local threats around an NPC worm from world boundaries, nearby opponent heads/bodies,
 * approaching trajectories, relative weights, and short-term decaying threat memory.
 */
class ThreatDetector {

    fun evaluate(
        selfWorm: WormEntity,
        npcState: NPCState,
        env: PerceivedEnvironment,
        worldWidth: Float,
        worldHeight: Float,
        boundaryInset: Float,
        outThreat: ThreatAssessment,
    ) {
        outThreat.reset()
        val x = selfWorm.headX
        val y = selfWorm.headY

        // 1. Boundary danger assessment
        val dLeft = (x - boundaryInset).coerceAtLeast(0f)
        val dRight = (worldWidth - boundaryInset - x).coerceAtLeast(0f)
        val dTop = (y - boundaryInset).coerceAtLeast(0f)
        val dBottom = (worldHeight - boundaryInset - y).coerceAtLeast(0f)
        val minBoundaryDist = minOf(minOf(dLeft, dRight), minOf(dTop, dBottom))
        outThreat.distanceToNearestBoundary = minBoundaryDist

        val boundaryWarnDist = 480f
        val boundaryDanger = ((boundaryWarnDist - minBoundaryDist) / boundaryWarnDist).coerceIn(0f, 1f)
        outThreat.boundaryDanger = boundaryDanger

        // 2. Opponent threat vector summation + open space estimation
        var escapeVx = 0f
        var escapeVy = 0f
        var maxThreatScore = 0f
        var threatSum = 0f
        var blockedSectors = 0

        for (i in 0 until env.opponentCount) {
            val opp = env.opponents[i]
            val oppWorm = opp.worm ?: continue

            val minDist = minOf(opp.headDistance, opp.nearestBodyDistance)
            val safeBodyThreshold = selfWorm.headRadius + oppWorm.segmentRadius + 165f
            val weightRatio = opp.opponentWeight.toFloat() / selfWorm.weight.coerceAtLeast(40L).toFloat()
            val weightDangerFactor = (0.75f + weightRatio * 0.40f).coerceIn(0.65f, 1.85f)
            val approachBonus = if (opp.approachingRate > 40f) {
                (opp.approachingRate / 450f).coerceIn(0f, 0.55f)
            } else {
                0f
            }

            // Compute threat from opponent head & closest body segment
            val distFactor = ((460f - minDist) / 460f).coerceIn(0f, 1f)
            val singleThreat = (distFactor * weightDangerFactor + approachBonus * distFactor).coerceIn(0f, 1.5f)
            threatSum += singleThreat

            if (minDist < safeBodyThreshold * 0.72f) {
                outThreat.immediateCollisionImminent = true
                blockedSectors++
            } else if (minDist < 280f) {
                blockedSectors++
            }

            val threatSourceX: Float
            val threatSourceY: Float
            if (opp.nearestBodyDistance < opp.headDistance) {
                threatSourceX = opp.nearestBodyX
                threatSourceY = opp.nearestBodyY
            } else {
                threatSourceX = oppWorm.headX
                threatSourceY = oppWorm.headY
            }

            val awayDx = x - threatSourceX
            val awayDy = y - threatSourceY
            val awayDist = hypot(awayDx, awayDy).coerceAtLeast(1f)
            val pushWeight = (singleThreat + 0.15f)
            escapeVx += (awayDx / awayDist) * pushWeight
            escapeVy += (awayDy / awayDist) * pushWeight

            if (singleThreat > maxThreatScore) {
                maxThreatScore = singleThreat
                outThreat.nearestThreatX = threatSourceX
                outThreat.nearestThreatY = threatSourceY
                outThreat.hasActiveThreat = singleThreat > 0.16f
            }
        }

        // Factor in short-term threat memory gently if no direct visual threat is stronger
        if (!outThreat.hasActiveThreat && npcState.hasThreatMemory) {
            val memDist = hypot(x - npcState.lastThreatX, y - npcState.lastThreatY).coerceAtLeast(1f)
            if (memDist < env.awarenessRadius * 0.85f) {
                val memFactor = npcState.lastThreatStrength * 0.45f
                escapeVx += ((x - npcState.lastThreatX) / memDist) * memFactor
                escapeVy += ((y - npcState.lastThreatY) / memDist) * memFactor
                threatSum += memFactor * 0.5f
                outThreat.nearestThreatX = npcState.lastThreatX
                outThreat.nearestThreatY = npcState.lastThreatY
            }
        }

        // Push escape vector inward away from walls
        if (boundaryDanger > 0f) {
            val inwardWeight = 0.6f + boundaryDanger * 2.2f
            if (dLeft < boundaryWarnDist) escapeVx += ((boundaryWarnDist - dLeft) / boundaryWarnDist) * inwardWeight
            if (dRight < boundaryWarnDist) escapeVx -= ((boundaryWarnDist - dRight) / boundaryWarnDist) * inwardWeight
            if (dTop < boundaryWarnDist) escapeVy += ((boundaryWarnDist - dTop) / boundaryWarnDist) * inwardWeight
            if (dBottom < boundaryWarnDist) escapeVy -= ((boundaryWarnDist - dBottom) / boundaryWarnDist) * inwardWeight
        }

        outThreat.opponentDanger = (threatSum * 0.85f).coerceIn(0f, 1f)
        outThreat.overallDanger = maxOf(outThreat.boundaryDanger, outThreat.opponentDanger)
        outThreat.availableOpenSpaceRatio = (1f - blockedSectors * 0.22f - boundaryDanger * 0.35f)
            .coerceIn(0.1f, 1f)

        outThreat.suggestedEscapeHeading = if (hypot(escapeVx, escapeVy) > 0.05f) {
            atan2(escapeVy, escapeVx)
        } else {
            WormEntity.normalizeAngle(selfWorm.headingRadians + PI.toFloat() * 0.7f * npcState.preferredFlankSign)
        }

        // Keep steering angle softly inside arena center if pinned against corner
        if (boundaryDanger > 0.7f) {
            val toCenterX = worldWidth * 0.5f - x
            val toCenterY = worldHeight * 0.5f - y
            val centerAngle = atan2(toCenterY, toCenterX)
            val blendedX = cos(outThreat.suggestedEscapeHeading) * 0.45f + cos(centerAngle) * 0.55f
            val blendedY = sin(outThreat.suggestedEscapeHeading) * 0.45f + sin(centerAngle) * 0.55f
            outThreat.suggestedEscapeHeading = atan2(blendedY, blendedX)
        }
    }
}
