package com.example.game.rendering

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import com.example.customization.ArenaThemeDefinition
import com.example.customization.SkinDefinition
import com.example.game.core.GameConfig
import com.example.game.core.GameConstants
import com.example.game.world.GameWorld
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

/**
 * Pure Android Canvas 2D renderer for Cash Crawl.
 * Uses pre-allocated Paint and RectF objects to eliminate per-frame GC churn on 3 GB RAM devices.
 * Renders the customizable 8,000 x 8,000 square arena, camera-culled grid, decorative circular
 * vault markings, world perimeter boundary, and active player worm.
 */
class GameRenderer {

    private val wormRenderer = WormRenderer()
    private val moneyPickupRenderer = MoneyPickupRenderer()
    private val visibleBounds = RectF()
    private val arenaRectScreen = RectF()

    private val voidBackgroundPaint = Paint().apply {
        style = Paint.Style.FILL
    }

    private val arenaFloorPaint = Paint().apply {
        style = Paint.Style.FILL
    }

    private val majorGridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    private val subGridPaint = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
    }

    private val vaultRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }

    private val vaultGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val decorativeAccentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }

    private val boundaryOuterGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }

    private val boundaryBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }

    private val boundaryTrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }

    private var cachedShaderHeight = -1
    private var cachedThemeId: String? = null

    private val npcNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }

    private val npcNameOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF06111F.toInt()
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        style = Paint.Style.STROKE
    }

    fun render(
        canvas: Canvas,
        world: GameWorld,
        camera: Camera2D,
        config: GameConfig,
        arenaTheme: ArenaThemeDefinition,
        playerSkin: SkinDefinition,
        skinResolver: ((String) -> SkinDefinition)? = null,
    ) {
        val width = canvas.width
        val height = canvas.height
        if (width <= 0 || height <= 0) return

        camera.setViewportSize(width, height)

        // 1. Out-of-bounds void backdrop
        voidBackgroundPaint.color = arenaTheme.voidColorArgb
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), voidBackgroundPaint)

        // 2. Arena floor rectangle in screen space
        val leftScreen = camera.worldToScreenX(0f)
        val topScreen = camera.worldToScreenY(0f)
        val rightScreen = camera.worldToScreenX(world.width)
        val bottomScreen = camera.worldToScreenY(world.height)
        arenaRectScreen.set(leftScreen, topScreen, rightScreen, bottomScreen)

        if (cachedShaderHeight != height || cachedThemeId != arenaTheme.id) {
            arenaFloorPaint.shader = LinearGradient(
                0f,
                0f,
                0f,
                height.toFloat(),
                arenaTheme.backgroundTopArgb,
                arenaTheme.backgroundBottomArgb,
                Shader.TileMode.CLAMP,
            )
            cachedShaderHeight = height
            cachedThemeId = arenaTheme.id
        }

        canvas.save()
        canvas.clipRect(arenaRectScreen)
        canvas.drawRect(arenaRectScreen, arenaFloorPaint)

        // 3. Camera-culled grid lines
        if (config.showGrid) {
            drawCulledGrid(canvas, world, camera, config, arenaTheme)
        }

        // 4. Decorative circular arena markings & subtle vault rings
        drawArenaMarkings(canvas, world, camera, config, arenaTheme)

        // 5. Camera-culled collectible money objects across the 8,000 x 8,000 world
        camera.getVisibleWorldBounds(visibleBounds, paddingWorldUnits = 110f)
        moneyPickupRenderer.drawVisiblePickups(
            canvas = canvas,
            world = world,
            camera = camera,
            visibleWorldBounds = visibleBounds,
            config = config,
        )

        // 6. Alive test NPC worms with compact visible name tags
        val npcBoundsPadding = 260f
        camera.getVisibleWorldBounds(visibleBounds, paddingWorldUnits = npcBoundsPadding)
        for (i in world.npcWorms.indices) {
            val npc = world.npcWorms[i]
            if (!npc.isAlive) continue
            val npcSkin = skinResolver?.invoke(npc.skinId) ?: playerSkin
            wormRenderer.drawWorm(
                canvas = canvas,
                worm = npc,
                skin = npcSkin,
                camera = camera,
                config = config,
            )
            if (npc.headX in visibleBounds.left..visibleBounds.right &&
                npc.headY in visibleBounds.top..visibleBounds.bottom
            ) {
                val labelX = camera.worldToScreenX(npc.headX)
                val labelY = camera.worldToScreenY(npc.headY - npc.headRadius - 14f)
                val labelSize = (15f * camera.zoom).coerceIn(10f, 18f)
                npcNameOutlinePaint.textSize = labelSize
                npcNameOutlinePaint.strokeWidth = (3f * camera.zoom).coerceIn(1.5f, 3.6f)
                npcNamePaint.textSize = labelSize
                canvas.drawText(npc.displayName, labelX, labelY, npcNameOutlinePaint)
                canvas.drawText(npc.displayName, labelX, labelY, npcNamePaint)
            }
        }

        // 7. Player worm character (drawn above NPCs when alive)
        if (world.playerWorm.isAlive) {
            wormRenderer.drawWorm(
                canvas = canvas,
                worm = world.playerWorm,
                skin = playerSkin,
                camera = camera,
                config = config,
            )
        }

        // 8. Soft collection ring & elimination burst feedback
        moneyPickupRenderer.drawCollectionEffects(
            canvas = canvas,
            effects = world.visualEffects,
            camera = camera,
        )
        moneyPickupRenderer.drawEliminationEffects(
            canvas = canvas,
            effects = world.eliminationEffects,
            camera = camera,
        )

        canvas.restore()

        // 9. World perimeter boundary
        drawWorldBoundary(canvas, camera, config, arenaTheme)
    }

    private fun drawCulledGrid(
        canvas: Canvas,
        world: GameWorld,
        camera: Camera2D,
        config: GameConfig,
        arenaTheme: ArenaThemeDefinition,
    ) {
        camera.getVisibleWorldBounds(visibleBounds)
        val step = world.config.majorGridStep
        val gridAlpha = (arenaTheme.gridOpacity * 255f).toInt().coerceIn(40, 255)

        if (config.drawSubGrid) {
            subGridPaint.color = arenaTheme.gridSubColorArgb
            subGridPaint.alpha = (gridAlpha * 0.72f).toInt()
            val subDiv = config.graphicsQuality.gridSubdivisions.coerceAtLeast(2)
            val subStep = step / subDiv

            val startX = floor((visibleBounds.left / subStep).toDouble()).toFloat() * subStep
            val endX = ceil((visibleBounds.right / subStep).toDouble()).toFloat() * subStep
            var x = max(0f, startX)
            while (x <= endX && x <= world.width) {
                val sx = camera.worldToScreenX(x)
                canvas.drawLine(
                    sx,
                    camera.worldToScreenY(visibleBounds.top),
                    sx,
                    camera.worldToScreenY(visibleBounds.bottom),
                    subGridPaint,
                )
                x += subStep
            }

            val startY = floor((visibleBounds.top / subStep).toDouble()).toFloat() * subStep
            val endY = ceil((visibleBounds.bottom / subStep).toDouble()).toFloat() * subStep
            var y = max(0f, startY)
            while (y <= endY && y <= world.height) {
                val sy = camera.worldToScreenY(y)
                canvas.drawLine(
                    camera.worldToScreenX(visibleBounds.left),
                    sy,
                    camera.worldToScreenX(visibleBounds.right),
                    sy,
                    subGridPaint,
                )
                y += subStep
            }
        }

        majorGridPaint.color = arenaTheme.gridMajorColorArgb
        majorGridPaint.alpha = gridAlpha

        val startMajorX = floor((visibleBounds.left / step).toDouble()).toFloat() * step
        val endMajorX = ceil((visibleBounds.right / step).toDouble()).toFloat() * step
        var mx = max(0f, startMajorX)
        while (mx <= endMajorX && mx <= world.width) {
            val sx = camera.worldToScreenX(mx)
            canvas.drawLine(
                sx,
                camera.worldToScreenY(visibleBounds.top),
                sx,
                camera.worldToScreenY(visibleBounds.bottom),
                majorGridPaint,
            )
            mx += step
        }

        val startMajorY = floor((visibleBounds.top / step).toDouble()).toFloat() * step
        val endMajorY = ceil((visibleBounds.bottom / step).toDouble()).toFloat() * step
        var my = max(0f, startMajorY)
        while (my <= endMajorY && my <= world.height) {
            val sy = camera.worldToScreenY(my)
            canvas.drawLine(
                camera.worldToScreenX(visibleBounds.left),
                sy,
                camera.worldToScreenX(visibleBounds.right),
                sy,
                majorGridPaint,
            )
            my += step
        }
    }

    private fun drawArenaMarkings(
        canvas: Canvas,
        world: GameWorld,
        camera: Camera2D,
        config: GameConfig,
        arenaTheme: ArenaThemeDefinition,
    ) {
        val cx = camera.worldToScreenX(world.centerX)
        val cy = camera.worldToScreenY(world.centerY)

        if (config.drawGlowAccents) {
            vaultGlowPaint.color = withAlpha(arenaTheme.decorativeColorArgb, 36)
            canvas.drawCircle(
                cx,
                cy,
                world.config.centerVaultRadius * 0.85f * camera.zoom,
                vaultGlowPaint,
            )
        }

        world.previewVaultRings.forEachIndexed { index, worldRadius ->
            val screenRadius = worldRadius * camera.zoom
            vaultRingPaint.strokeWidth = if (index == 1) 4f else 2.2f
            vaultRingPaint.color = if (index == 1) {
                withAlpha(arenaTheme.accentRingPrimaryArgb, 115)
            } else {
                withAlpha(arenaTheme.accentRingSecondaryArgb, 75)
            }
            canvas.drawCircle(cx, cy, screenRadius, vaultRingPaint)
        }

        // Subtle quadrant landmark rings in outer sectors so movement across the 8000x8000 arena feels spatial
        camera.getVisibleWorldBounds(visibleBounds, paddingWorldUnits = 420f)
        val landmarkRadius = 220f * camera.zoom
        decorativeAccentPaint.color = withAlpha(arenaTheme.decorativeColorArgb, 55)
        for (qx in 2000..6000 step 2000) {
            for (qy in 2000..6000 step 2000) {
                if (qx == 4000 && qy == 4000) continue
                val wx = qx.toFloat()
                val wy = qy.toFloat()
                if (wx in visibleBounds.left..visibleBounds.right &&
                    wy in visibleBounds.top..visibleBounds.bottom
                ) {
                    val sx = camera.worldToScreenX(wx)
                    val sy = camera.worldToScreenY(wy)
                    canvas.drawCircle(sx, sy, landmarkRadius, decorativeAccentPaint)
                    canvas.drawCircle(sx, sy, landmarkRadius * 0.45f, decorativeAccentPaint)
                }
            }
        }
    }

    private fun drawWorldBoundary(
        canvas: Canvas,
        camera: Camera2D,
        config: GameConfig,
        arenaTheme: ArenaThemeDefinition,
    ) {
        val strokeScreen = (GameConstants.BOUNDARY_STROKE_WORLD_WIDTH * camera.zoom)
            .coerceIn(5f, 22f)

        if (config.drawGlowAccents) {
            boundaryOuterGlowPaint.color = withAlpha(arenaTheme.boundaryColorArgb, 72)
            boundaryOuterGlowPaint.strokeWidth = strokeScreen * 2.2f
            canvas.drawRect(arenaRectScreen, boundaryOuterGlowPaint)
        }

        boundaryBorderPaint.color = arenaTheme.boundaryColorArgb
        boundaryBorderPaint.strokeWidth = strokeScreen
        canvas.drawRect(arenaRectScreen, boundaryBorderPaint)

        boundaryTrimPaint.color = arenaTheme.boundaryTrimColorArgb
        boundaryTrimPaint.strokeWidth = (strokeScreen * 0.28f).coerceAtLeast(2f)
        canvas.drawRect(arenaRectScreen, boundaryTrimPaint)
    }

    private fun withAlpha(argb: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(argb), Color.green(argb), Color.blue(argb))
}
