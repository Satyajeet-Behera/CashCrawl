package com.example.game.rendering

import android.graphics.RectF
import com.example.game.core.GameConstants
import com.example.game.entities.WormEntity
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Dynamic 2D landscape-aware camera with smooth exponential head tracking,
 * forward look-ahead offset, world-boundary awareness, and growth-based zoom interpolation.
 */
class Camera2D(
    worldX: Float = GameConstants.WORLD_CENTER_X,
    worldY: Float = GameConstants.WORLD_CENTER_Y,
    zoom: Float = GameConstants.SMALL_WORM_ZOOM,
) {
    var x: Float = worldX
        private set
    var y: Float = worldY
        private set
    var minZoom: Float = GameConstants.MIN_GAMEPLAY_ZOOM
    var maxZoom: Float = GameConstants.MAX_GAMEPLAY_ZOOM
    var zoom: Float = zoom.coerceIn(minZoom, maxZoom)
        private set
    var targetZoom: Float = this.zoom
        private set

    var viewportWidth: Int = 1
        private set
    var viewportHeight: Int = 1
        private set

    var trackingSpeed: Float = GameConstants.CAMERA_TRACKING_SPEED
    var lookAheadDistance: Float = GameConstants.CAMERA_LOOKAHEAD_DISTANCE
    var zoomSmoothSpeed: Float = GameConstants.CAMERA_ZOOM_SMOOTH_SPEED

    fun configureZoomBounds(minGameplayZoom: Float, maxGameplayZoom: Float) {
        minZoom = minGameplayZoom.coerceAtLeast(0.25f)
        maxZoom = maxGameplayZoom.coerceAtLeast(minZoom)
        zoom = zoom.coerceIn(minZoom, maxZoom)
        targetZoom = targetZoom.coerceIn(minZoom, maxZoom)
    }

    fun setViewportSize(width: Int, height: Int) {
        viewportWidth = max(1, width)
        viewportHeight = max(1, height)
    }

    fun setPosition(worldX: Float, worldY: Float) {
        x = clampWorldX(worldX)
        y = clampWorldY(worldY)
    }

    fun setZoom(newZoom: Float): Float {
        val clamped = newZoom.coerceIn(minZoom, maxZoom)
        zoom = clamped
        targetZoom = clamped
        return clamped
    }

    /**
     * Updates target zoom based on the worm's normalized growth factor (0f = small, 1f = large).
     * Smoothly transitions over subsequent frames during [update].
     */
    fun setTargetZoomForGrowth(growthFactor: Float, immediate: Boolean = false): Float {
        val computed = computeZoomForGrowthFactor(growthFactor, minZoom, maxZoom)
        targetZoom = computed
        if (immediate) {
            zoom = computed
        }
        return computed
    }

    fun snapToWorm(worm: WormEntity) {
        targetZoom = computeZoomForGrowthFactor(worm.growthFactor)
        zoom = targetZoom
        val desiredX = worm.headX + cos(worm.headingRadians) * lookAheadDistance
        val desiredY = worm.headY + sin(worm.headingRadians) * lookAheadDistance
        x = clampWorldX(desiredX)
        y = clampWorldY(desiredY)
    }

    /**
     * Smoothly interpolates camera zoom and position toward the worm's head plus
     * a subtle forward-looking offset in the worm's travel direction.
     */
    fun update(worm: WormEntity, dtSeconds: Float) {
        if (dtSeconds <= 0f) return

        targetZoom = computeZoomForGrowthFactor(worm.growthFactor, minZoom, maxZoom)
        val zoomAlpha = 1f - exp((-zoomSmoothSpeed * dtSeconds).toDouble()).toFloat()
        zoom = (zoom + (targetZoom - zoom) * zoomAlpha)
            .coerceIn(minZoom, maxZoom)

        val desiredX = worm.headX + cos(worm.headingRadians) * lookAheadDistance
        val desiredY = worm.headY + sin(worm.headingRadians) * lookAheadDistance

        val clampedDesiredX = clampWorldX(desiredX)
        val clampedDesiredY = clampWorldY(desiredY)

        val posAlpha = 1f - exp((-trackingSpeed * dtSeconds).toDouble()).toFloat()
        x = clampWorldX(x + (clampedDesiredX - x) * posAlpha)
        y = clampWorldY(y + (clampedDesiredY - y) * posAlpha)
    }

    fun resetToArenaCenter(): Float {
        x = GameConstants.WORLD_CENTER_X
        y = GameConstants.WORLD_CENTER_Y
        targetZoom = GameConstants.SMALL_WORM_ZOOM.coerceIn(minZoom, maxZoom)
        zoom = targetZoom
        return zoom
    }

    fun worldToScreenX(worldX: Float): Float =
        (worldX - x) * zoom + viewportWidth * 0.5f

    fun worldToScreenY(worldY: Float): Float =
        (worldY - y) * zoom + viewportHeight * 0.5f

    fun screenToWorldX(screenX: Float): Float =
        (screenX - viewportWidth * 0.5f) / zoom + x

    fun screenToWorldY(screenY: Float): Float =
        (screenY - viewportHeight * 0.5f) / zoom + y

    /**
     * Populates [outRect] with the visible world rectangle for efficient draw culling.
     */
    fun getVisibleWorldBounds(outRect: RectF, paddingWorldUnits: Float = 140f) {
        val halfW = (viewportWidth * 0.5f) / zoom + paddingWorldUnits
        val halfH = (viewportHeight * 0.5f) / zoom + paddingWorldUnits
        outRect.set(
            max(0f, x - halfW),
            max(0f, y - halfH),
            min(GameConstants.WORLD_WIDTH, x + halfW),
            min(GameConstants.WORLD_HEIGHT, y + halfH),
        )
    }

    private fun clampWorldX(candidateX: Float): Float {
        val halfVisibleW = (viewportWidth * 0.5f) / zoom
        val edgeOverscan = 160f
        val minX = min(GameConstants.WORLD_CENTER_X, max(0f, halfVisibleW - edgeOverscan))
        val maxX = max(GameConstants.WORLD_CENTER_X, GameConstants.WORLD_WIDTH - max(0f, halfVisibleW - edgeOverscan))
        return candidateX.coerceIn(minX, maxX)
    }

    private fun clampWorldY(candidateY: Float): Float {
        val halfVisibleH = (viewportHeight * 0.5f) / zoom
        val edgeOverscan = 120f
        val minY = min(GameConstants.WORLD_CENTER_Y, max(0f, halfVisibleH - edgeOverscan))
        val maxY = max(GameConstants.WORLD_CENTER_Y, GameConstants.WORLD_HEIGHT - max(0f, halfVisibleH - edgeOverscan))
        return candidateY.coerceIn(minY, maxY)
    }

    companion object {
        fun computeZoomForGrowthFactor(
            growthFactor: Float,
            minZoom: Float = GameConstants.MIN_GAMEPLAY_ZOOM,
            maxZoom: Float = GameConstants.MAX_GAMEPLAY_ZOOM,
        ): Float {
            val g = growthFactor.coerceIn(0f, 1f)
            val raw = if (g <= 0.5f) {
                val t = g / 0.5f
                GameConstants.SMALL_WORM_ZOOM +
                    (GameConstants.MEDIUM_WORM_ZOOM - GameConstants.SMALL_WORM_ZOOM) * t
            } else {
                val t = (g - 0.5f) / 0.5f
                GameConstants.MEDIUM_WORM_ZOOM +
                    (GameConstants.LARGE_WORM_ZOOM - GameConstants.MEDIUM_WORM_ZOOM) * t
            }
            return raw.coerceIn(minZoom, maxZoom)
        }
    }
}
