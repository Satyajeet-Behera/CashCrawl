package com.example.game.rendering

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.ui.graphics.toArgb
import com.example.customization.SkinDefinition
import com.example.customization.SkinPattern
import com.example.game.core.GameConfig
import com.example.game.entities.WormEntity
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-contrast, allocation-free Android Canvas renderer for WormEntity.
 * Renders tapered, smoothly connected body segments with skin patterns, highlights,
 * expressive directional eyes, smile, and optional accessories.
 */
class WormRenderer {

    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x45000000
        style = Paint.Style.FILL
    }

    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF050C17.toInt()
        style = Paint.Style.FILL
    }

    private val rimLightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x55FFFFFF
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    private val segmentFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val patternPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val patternStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }

    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x48FFFFFF
        style = Paint.Style.FILL
    }

    private val eyeWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val eyeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF050C17.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 2.2f
    }

    private val pupilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF071426.toInt()
        style = Paint.Style.FILL
    }

    private val cheekPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x70FF6B8A
        style = Paint.Style.FILL
    }

    private val smilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF071426.toInt()
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 3.2f
    }

    private val crownFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFD84D.toInt()
        style = Paint.Style.FILL
    }

    private val crownStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFB88100.toInt()
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 2.5f
    }

    private val smileRect = RectF()
    private val crownPath = Path()

    private val boostTrailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    fun drawWorm(
        canvas: Canvas,
        worm: WormEntity,
        skin: SkinDefinition,
        camera: Camera2D,
        config: GameConfig,
    ) {
        if (!worm.isAlive) return
        val zoom = camera.zoom
        val primaryArgb = skin.primaryColor.toArgb()
        val secondaryArgb = skin.secondaryColor.toArgb()
        val bellyArgb = skin.bellyColor.toArgb()
        val accentArgb = skin.accentColor.toArgb()

        val count = worm.segmentCount
        val segRadiusBase = worm.segmentRadius * zoom
        val outlineWidth = (3.2f * zoom).coerceIn(1.8f, 4.5f)
        val drawShadows = config.graphicsQuality != com.example.data.GraphicsQuality.LOW

        // 0. Subtle high-contrast boost aura & speed trail when boosting
        if (worm.boostBlend > 0.04f) {
            val boostAlpha = (worm.boostBlend * 92f).toInt().coerceIn(8, 105)
            boostTrailPaint.color = android.graphics.Color.argb(
                boostAlpha,
                android.graphics.Color.red(accentArgb),
                android.graphics.Color.green(accentArgb),
                android.graphics.Color.blue(accentArgb),
            )
            val tailStep = if (config.graphicsQuality == com.example.data.GraphicsQuality.LOW) 3 else 2
            for (i in count - 1 downTo 0 step tailStep) {
                val r = segmentRadiusForIndex(i, count, segRadiusBase)
                val sx = camera.worldToScreenX(worm.segmentX[i])
                val sy = camera.worldToScreenY(worm.segmentY[i])
                canvas.drawCircle(sx, sy, r * (1.28f + 0.14f * worm.boostBlend), boostTrailPaint)
            }
            val hxBoost = camera.worldToScreenX(worm.headX)
            val hyBoost = camera.worldToScreenY(worm.headY)
            canvas.drawCircle(
                hxBoost,
                hyBoost,
                worm.headRadius * zoom * (1.32f + 0.14f * worm.boostBlend),
                boostTrailPaint,
            )
        }

        // 1. Optional soft drop shadow pass beneath the body
        if (drawShadows) {
            val shadowOffset = 6f * zoom
            for (i in count - 1 downTo 0) {
                val r = segmentRadiusForIndex(i, count, segRadiusBase)
                val sx = camera.worldToScreenX(worm.segmentX[i])
                val sy = camera.worldToScreenY(worm.segmentY[i]) + shadowOffset
                canvas.drawCircle(sx, sy, r + outlineWidth * 0.6f, shadowPaint)
            }
            val hxShadow = camera.worldToScreenX(worm.headX)
            val hyShadow = camera.worldToScreenY(worm.headY) + shadowOffset
            canvas.drawCircle(hxShadow, hyShadow, worm.headRadius * zoom + outlineWidth, shadowPaint)
        }

        // 2. Draw body segments from tail to neck so forward segments naturally overlap
        for (i in count - 1 downTo 0) {
            val sx = camera.worldToScreenX(worm.segmentX[i])
            val sy = camera.worldToScreenY(worm.segmentY[i])
            val r = segmentRadiusForIndex(i, count, segRadiusBase)

            // High-contrast dark outline
            canvas.drawCircle(sx, sy, r + outlineWidth, outlinePaint)

            // Patterned body fill
            segmentFillPaint.color = when (skin.pattern) {
                SkinPattern.CLASSIC_BANDS -> if (i % 2 == 0) primaryArgb else secondaryArgb
                SkinPattern.SKY_RIBBON -> if (i % 3 == 0) accentArgb else primaryArgb
                SkinPattern.GOLD_SPOTS -> primaryArgb
                SkinPattern.MINT_CHEVRON -> if (i % 2 == 0) primaryArgb else secondaryArgb
                SkinPattern.ROYAL_CROWN -> if (i % 2 == 0) primaryArgb else secondaryArgb
                SkinPattern.COSMIC_NEON -> if (i % 2 == 0) primaryArgb else secondaryArgb
            }
            canvas.drawCircle(sx, sy, r, segmentFillPaint)

            // Accent markings per skin pattern
            when (skin.pattern) {
                SkinPattern.GOLD_SPOTS -> {
                    patternPaint.color = accentArgb
                    canvas.drawCircle(sx, sy - r * 0.14f, r * 0.34f, patternPaint)
                }
                SkinPattern.COSMIC_NEON -> {
                    patternStrokePaint.color = accentArgb
                    patternStrokePaint.strokeWidth = (2.4f * zoom).coerceAtLeast(1.4f)
                    canvas.drawCircle(sx, sy, r * 0.68f, patternStrokePaint)
                }
                else -> {
                    patternPaint.color = bellyArgb
                    patternPaint.alpha = 110
                    canvas.drawCircle(sx, sy + r * 0.22f, r * 0.52f, patternPaint)
                    patternPaint.alpha = 255
                }
            }

            // Gloss highlight for arcade depth
            canvas.drawCircle(sx - r * 0.28f, sy - r * 0.30f, r * 0.25f, highlightPaint)
        }

        // 3. Draw Worm Head
        val headSx = camera.worldToScreenX(worm.headX)
        val headSy = camera.worldToScreenY(worm.headY)
        val headR = worm.headRadius * zoom
        val heading = worm.headingRadians
        val fwdX = cos(heading)
        val fwdY = sin(heading)
        val perpX = -fwdY
        val perpY = fwdX

        // Crisp dark outline + subtle light rim for dark backgrounds
        canvas.drawCircle(headSx, headSy, headR + outlineWidth * 1.15f, outlinePaint)
        segmentFillPaint.color = primaryArgb
        canvas.drawCircle(headSx, headSy, headR, segmentFillPaint)
        rimLightPaint.strokeWidth = (1.8f * zoom).coerceAtLeast(1.2f)
        canvas.drawCircle(headSx, headSy, headR - 1f, rimLightPaint)

        // Forehead specular highlight
        canvas.drawCircle(
            headSx + fwdX * headR * 0.15f - perpX * headR * 0.28f,
            headSy + fwdY * headR * 0.15f - perpY * headR * 0.28f,
            headR * 0.28f,
            highlightPaint,
        )

        // Rosy cheeks
        val cheekForward = headR * 0.22f
        val cheekLateral = headR * 0.62f
        canvas.drawCircle(
            headSx + fwdX * cheekForward + perpX * cheekLateral,
            headSy + fwdY * cheekForward + perpY * cheekLateral,
            headR * 0.18f,
            cheekPaint,
        )
        canvas.drawCircle(
            headSx + fwdX * cheekForward - perpX * cheekLateral,
            headSy + fwdY * cheekForward - perpY * cheekLateral,
            headR * 0.18f,
            cheekPaint,
        )

        // Expressive Eyes facing travel direction, pupils glancing toward target heading
        val eyeForward = headR * 0.26f
        val eyeLateral = headR * 0.44f
        val eyeRadius = headR * 0.27f
        val pupilRadius = eyeRadius * 0.56f
        val lookX = cos(worm.targetHeadingRadians)
        val lookY = sin(worm.targetHeadingRadians)

        for (side in -1..1 step 2) {
            val ex = headSx + fwdX * eyeForward + perpX * eyeLateral * side
            val ey = headSy + fwdY * eyeForward + perpY * eyeLateral * side
            canvas.drawCircle(ex, ey, eyeRadius, eyeWhitePaint)
            canvas.drawCircle(ex, ey, eyeRadius, eyeBorderPaint)

            val px = ex + lookX * eyeRadius * 0.30f
            val py = ey + lookY * eyeRadius * 0.30f
            canvas.drawCircle(px, py, pupilRadius, pupilPaint)
            canvas.drawCircle(
                px - eyeRadius * 0.14f,
                py - eyeRadius * 0.18f,
                pupilRadius * 0.34f,
                eyeWhitePaint,
            )
        }

        // Cute arcade smile positioned near front of face
        val smileCenterX = headSx + fwdX * headR * 0.50f
        val smileCenterY = headSy + fwdY * headR * 0.50f
        val smileR = headR * 0.26f
        smileRect.set(
            smileCenterX - smileR,
            smileCenterY - smileR,
            smileCenterX + smileR,
            smileCenterY + smileR,
        )
        smilePaint.strokeWidth = (2.8f * zoom).coerceIn(1.8f, 4f)
        val headingDeg = Math.toDegrees(heading.toDouble()).toFloat()
        canvas.drawArc(smileRect, headingDeg - 48f, 96f, false, smilePaint)

        // Optional royal crown accessory
        if (skin.hasCrownAccessory) {
            val crownBaseX = headSx - fwdX * headR * 0.25f
            val crownBaseY = headSy - fwdY * headR * 0.25f - headR * 0.65f
            val cw = headR * 0.52f
            val ch = headR * 0.48f
            crownPath.reset()
            crownPath.moveTo(crownBaseX - cw, crownBaseY)
            crownPath.lineTo(crownBaseX - cw * 1.1f, crownBaseY - ch * 0.85f)
            crownPath.lineTo(crownBaseX - cw * 0.4f, crownBaseY - ch * 0.38f)
            crownPath.lineTo(crownBaseX, crownBaseY - ch)
            crownPath.lineTo(crownBaseX + cw * 0.4f, crownBaseY - ch * 0.38f)
            crownPath.lineTo(crownBaseX + cw * 1.1f, crownBaseY - ch * 0.85f)
            crownPath.lineTo(crownBaseX + cw, crownBaseY)
            crownPath.close()
            canvas.drawPath(crownPath, crownFillPaint)
            crownStrokePaint.strokeWidth = (2.2f * zoom).coerceAtLeast(1.4f)
            canvas.drawPath(crownPath, crownStrokePaint)
        }
    }

    private fun segmentRadiusForIndex(index: Int, totalCount: Int, baseRadius: Float): Float {
        val fromTail = totalCount - 1 - index
        return when {
            fromTail == 0 -> baseRadius * 0.54f
            fromTail == 1 -> baseRadius * 0.68f
            fromTail == 2 -> baseRadius * 0.82f
            fromTail == 3 -> baseRadius * 0.92f
            else -> baseRadius
        }
    }
}
