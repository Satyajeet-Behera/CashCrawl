package com.example.game.ai.steering

import com.example.game.core.GameConstants
import com.example.game.entities.WormEntity
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Evaluates square-arena perimeter proximity and computes smooth inward escape headings
 * before an NPC's head can reach the deadly world boundary.
 */
class BoundaryAvoidance {

    fun computeSafeInwardHeading(
        worm: WormEntity,
        desiredHeadingRadians: Float,
        worldWidth: Float = GameConstants.WORLD_WIDTH,
        worldHeight: Float = GameConstants.WORLD_HEIGHT,
        boundaryInset: Float = GameConstants.BOUNDARY_COLLISION_INSET,
    ): Float {
        val x = worm.headX
        val y = worm.headY
        val warnMargin = 420f
        val dLeft = x - boundaryInset
        val dRight = worldWidth - boundaryInset - x
        val dTop = y - boundaryInset
        val dBottom = worldHeight - boundaryInset - y

        val minD = minOf(minOf(dLeft, dRight), minOf(dTop, dBottom))
        if (minD >= warnMargin) {
            return desiredHeadingRadians
        }

        // Urgent inward pull vector scales strongly as worm approaches the perimeter
        var pushX = 0f
        var pushY = 0f
        if (dLeft < warnMargin) pushX += ((warnMargin - dLeft) / warnMargin)
        if (dRight < warnMargin) pushX -= ((warnMargin - dRight) / warnMargin)
        if (dTop < warnMargin) pushY += ((warnMargin - dTop) / warnMargin)
        if (dBottom < warnMargin) pushY -= ((warnMargin - dBottom) / warnMargin)

        // Blend toward arena center when very close to corner or wall
        val centerDx = worldWidth * 0.5f - x
        val centerDy = worldHeight * 0.5f - y
        val centerDist = kotlin.math.hypot(centerDx, centerDy).coerceAtLeast(1f)
        val urgency = ((warnMargin - minD) / warnMargin).coerceIn(0f, 1f)
        val desiredWeight = (1f - urgency * 0.88f).coerceAtLeast(0.08f)

        val dirX = cos(desiredHeadingRadians) * desiredWeight +
            pushX * (1.4f + urgency * 2.1f) +
            (centerDx / centerDist) * (urgency * 1.1f)
        val dirY = sin(desiredHeadingRadians) * desiredWeight +
            pushY * (1.4f + urgency * 2.1f) +
            (centerDy / centerDist) * (urgency * 1.1f)

        return atan2(dirY, dirX)
    }

    fun isFuturePositionSafeFromBoundary(
        worldX: Float,
        worldY: Float,
        safetyMargin: Float,
        worldWidth: Float = GameConstants.WORLD_WIDTH,
        worldHeight: Float = GameConstants.WORLD_HEIGHT,
        boundaryInset: Float = GameConstants.BOUNDARY_COLLISION_INSET,
    ): Boolean {
        val minEdge = boundaryInset + safetyMargin
        return worldX >= minEdge &&
            worldX <= worldWidth - minEdge &&
            worldY >= minEdge &&
            worldY <= worldHeight - minEdge
    }
}
