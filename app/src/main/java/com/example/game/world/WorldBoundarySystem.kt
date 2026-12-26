package com.example.game.world

import com.example.game.core.GameConstants
import com.example.game.entities.WormEntity

/**
 * Enforces deadly world-boundary collision for both player and NPC worms in world space.
 * Only worm heads (accounting for headRadius vs. visible inner boundary inset) trigger elimination;
 * trailing body contact alone does not eliminate a worm.
 */
class WorldBoundarySystem(
    val worldWidth: Float = GameConstants.WORLD_WIDTH,
    val worldHeight: Float = GameConstants.WORLD_HEIGHT,
    val boundaryInset: Float = GameConstants.BOUNDARY_COLLISION_INSET,
) {
    fun isHeadTouchingBoundary(worm: WormEntity): Boolean {
        if (!worm.isAlive) return false
        val minCoord = boundaryInset + worm.headRadius
        val maxX = worldWidth - boundaryInset - worm.headRadius
        val maxY = worldHeight - boundaryInset - worm.headRadius
        return worm.headX <= minCoord ||
            worm.headX >= maxX ||
            worm.headY <= minCoord ||
            worm.headY >= maxY
    }

    fun detectBoundaryCollisions(
        worms: List<WormEntity>,
        outVictims: MutableList<WormEntity>,
    ) {
        outVictims.clear()
        for (i in worms.indices) {
            val worm = worms[i]
            if (isHeadTouchingBoundary(worm)) {
                outVictims.add(worm)
            }
        }
    }

    fun distanceToNearestBoundary(worldX: Float, worldY: Float): Float {
        val dLeft = (worldX - boundaryInset).coerceAtLeast(0f)
        val dRight = (worldWidth - boundaryInset - worldX).coerceAtLeast(0f)
        val dTop = (worldY - boundaryInset).coerceAtLeast(0f)
        val dBottom = (worldHeight - boundaryInset - worldY).coerceAtLeast(0f)
        return minOf(minOf(dLeft, dRight), minOf(dTop, dBottom))
    }
}
