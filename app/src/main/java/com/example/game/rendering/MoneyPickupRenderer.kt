package com.example.game.rendering

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.example.game.core.GameConfig
import com.example.game.money.MoneyPickup
import com.example.game.money.MoneyPickupType
import com.example.game.money.PickupVisualEffect
import com.example.game.world.GameWorld
import kotlin.math.sin

/**
 * Zero-allocation Canvas 2D renderer for all five Cash Crawl collectible denominations
 * and soft pickup feedback bursts.
 * Only renders pickups inside the active camera bounds via [WorldRegionManager].
 */
class MoneyPickupRenderer {

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x48000000
        style = Paint.Style.FILL
    }

    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF06111F.toInt()
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val accentFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val detailStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x80FFFFFF.toInt()
        style = Paint.Style.FILL
    }

    private val symbolTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF5D3900.toInt()
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    private val popupRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }

    private val popupTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    private val popupOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        style = Paint.Style.STROKE
        color = 0xFF06111F.toInt()
    }

    private val workRect = RectF()
    private val innerRect = RectF()
    private val workPath = Path()

    fun drawVisiblePickups(
        canvas: Canvas,
        world: GameWorld,
        camera: Camera2D,
        visibleWorldBounds: RectF,
        config: GameConfig,
    ) {
        val zoom = camera.zoom
        val time = world.worldTimeSeconds
        val drawGlow = config.drawGlowAccents
        val drawShadow = config.graphicsQuality != com.example.data.GraphicsQuality.LOW

        world.regionManager.forEachSlotInBounds(
            minX = visibleWorldBounds.left,
            minY = visibleWorldBounds.top,
            maxX = visibleWorldBounds.right,
            maxY = visibleWorldBounds.bottom,
        ) { slot ->
            val pickup = world.spawnManager.getPickupAtSlot(slot)
            if (!pickup.active || pickup.collected) return@forEachSlotInBounds
            drawPickup(
                canvas = canvas,
                pickup = pickup,
                camera = camera,
                zoom = zoom,
                worldTime = time,
                drawGlow = drawGlow,
                drawShadow = drawShadow,
            )
        }
    }

    fun drawCollectionEffects(
        canvas: Canvas,
        effects: Array<PickupVisualEffect>,
        camera: Camera2D,
    ) {
        val zoom = camera.zoom
        for (i in effects.indices) {
            val fx = effects[i]
            if (!fx.active) continue

            val p = fx.progress.coerceIn(0f, 1f)
            val sx = camera.worldToScreenX(fx.worldX)
            val sy = camera.worldToScreenY(fx.worldY)

            val alpha = ((1f - p) * 210f).toInt().coerceIn(0, 255)
            val ringRadius = (fx.baseRadius * (1.0f + p * 1.45f)) * zoom

            popupRingPaint.color = withAlpha(fx.colorArgb, alpha)
            popupRingPaint.strokeWidth = (3.4f * (1f - p * 0.5f) * zoom).coerceAtLeast(1.5f)
            canvas.drawCircle(sx, sy, ringRadius, popupRingPaint)

            val textOffsetY = -(14f + p * 34f) * zoom
            val textSize = (18f * zoom).coerceIn(11f, 24f)
            popupOutlinePaint.textSize = textSize
            popupOutlinePaint.strokeWidth = (3.2f * zoom).coerceIn(1.5f, 4f)
            popupOutlinePaint.alpha = alpha
            canvas.drawText(fx.label, sx, sy + textOffsetY, popupOutlinePaint)

            popupTextPaint.color = withAlpha(0xFFFFF5B8.toInt(), alpha)
            popupTextPaint.textSize = textSize
            canvas.drawText(fx.label, sx, sy + textOffsetY, popupTextPaint)
        }
    }

    fun drawEliminationEffects(
        canvas: Canvas,
        effects: Array<com.example.game.combat.EliminationVisualEffect>,
        camera: Camera2D,
    ) {
        val zoom = camera.zoom
        for (i in effects.indices) {
            val fx = effects[i]
            if (!fx.active) continue

            val p = fx.progress.coerceIn(0f, 1f)
            val sx = camera.worldToScreenX(fx.worldX)
            val sy = camera.worldToScreenY(fx.worldY)
            val alpha = ((1f - p) * 235f).toInt().coerceIn(0, 255)
            val radius = fx.radius * (1f + p * 2.4f) * zoom

            popupRingPaint.color = withAlpha(fx.colorArgb, alpha)
            popupRingPaint.strokeWidth = (5.0f * (1f - p * 0.6f) * zoom).coerceAtLeast(2f)
            canvas.drawCircle(sx, sy, radius, popupRingPaint)

            popupRingPaint.color = withAlpha(0xFFFFFFFF.toInt(), (alpha * 0.7f).toInt())
            popupRingPaint.strokeWidth = (2.4f * zoom).coerceAtLeast(1.2f)
            canvas.drawCircle(sx, sy, radius * 0.65f, popupRingPaint)
        }
    }

    private fun drawPickup(
        canvas: Canvas,
        pickup: MoneyPickup,
        camera: Camera2D,
        zoom: Float,
        worldTime: Float,
        drawGlow: Boolean,
        drawShadow: Boolean,
    ) {
        val def = pickup.definition
        val bobWorld = sin(worldTime * 3.1f + pickup.animPhase) * 3.2f
        val sx = camera.worldToScreenX(pickup.x)
        val sy = camera.worldToScreenY(pickup.y + bobWorld)
        val r = def.visualRadius * zoom * pickup.spawnProgress
        if (r < 2f) return

        val strokeW = (2.2f * zoom).coerceIn(1.2f, 3.4f)
        outlinePaint.strokeWidth = strokeW

        if (drawGlow) {
            glowPaint.color = withAlpha(def.primaryColorArgb, 58)
            canvas.drawCircle(sx, sy, r * 1.55f, glowPaint)
        }

        when (def.type) {
            MoneyPickupType.GOLD_COIN -> drawGoldCoin(canvas, sx, sy, r, def.primaryColorArgb, def.secondaryColorArgb, def.accentColorArgb, worldTime + pickup.animPhase, drawShadow)
            MoneyPickupType.BANKNOTE_BUNDLE -> drawBanknoteBundle(canvas, sx, sy, r, pickup.rotationRadians, def.primaryColorArgb, def.secondaryColorArgb, def.accentColorArgb, drawShadow)
            MoneyPickupType.CASH_STACK -> drawCashStack(canvas, sx, sy, r, pickup.rotationRadians, def.primaryColorArgb, def.secondaryColorArgb, def.accentColorArgb, drawShadow)
            MoneyPickupType.MONEY_BAG -> drawMoneyBag(canvas, sx, sy, r, def.primaryColorArgb, def.secondaryColorArgb, def.accentColorArgb, drawShadow)
            MoneyPickupType.GOLD_BAR -> drawGoldBar(canvas, sx, sy, r, pickup.rotationRadians, def.primaryColorArgb, def.secondaryColorArgb, def.accentColorArgb, worldTime + pickup.animPhase, drawShadow)
        }
    }

    private fun drawGoldCoin(
        canvas: Canvas,
        sx: Float,
        sy: Float,
        r: Float,
        primaryArgb: Int,
        secondaryArgb: Int,
        accentArgb: Int,
        phase: Float,
        drawShadow: Boolean,
    ) {
        if (drawShadow) {
            canvas.drawCircle(sx, sy + r * 0.24f, r * 0.96f, shadowPaint)
        }
        fillPaint.color = secondaryArgb
        canvas.drawCircle(sx, sy, r, fillPaint)
        canvas.drawCircle(sx, sy, r, outlinePaint)

        fillPaint.color = primaryArgb
        canvas.drawCircle(sx, sy - r * 0.05f, r * 0.80f, fillPaint)

        detailStrokePaint.color = accentArgb
        detailStrokePaint.strokeWidth = (r * 0.12f).coerceAtLeast(1.2f)
        canvas.drawCircle(sx, sy, r * 0.64f, detailStrokePaint)

        symbolTextPaint.color = 0xFF6A4000.toInt()
        symbolTextPaint.textSize = r * 0.98f
        val textOffset = (symbolTextPaint.descent() + symbolTextPaint.ascent()) * 0.5f
        canvas.drawText("$", sx, sy - textOffset, symbolTextPaint)

        // Dynamic sparkle glint
        val glintFactor = 0.55f + 0.45f * sin(phase * 2.4f)
        highlightPaint.alpha = (glintFactor * 165f).toInt().coerceIn(40, 200)
        canvas.drawCircle(sx - r * 0.34f, sy - r * 0.34f, r * 0.20f, highlightPaint)
        highlightPaint.alpha = 128
    }

    private fun drawBanknoteBundle(
        canvas: Canvas,
        sx: Float,
        sy: Float,
        r: Float,
        rotationRad: Float,
        primaryArgb: Int,
        secondaryArgb: Int,
        accentArgb: Int,
        drawShadow: Boolean,
    ) {
        canvas.save()
        canvas.translate(sx, sy)
        canvas.rotate(Math.toDegrees(rotationRad.toDouble()).toFloat())

        val halfW = r * 1.18f
        val halfH = r * 0.72f
        val corner = r * 0.22f

        if (drawShadow) {
            workRect.set(-halfW, -halfH + r * 0.20f, halfW, halfH + r * 0.20f)
            canvas.drawRoundRect(workRect, corner, corner, shadowPaint)
        }

        // Underlying lower bill layer for folded/stacked silhouette
        workRect.set(-halfW * 0.95f, -halfH * 0.78f, halfW * 1.04f, halfH * 1.12f)
        fillPaint.color = secondaryArgb
        canvas.drawRoundRect(workRect, corner, corner, fillPaint)
        canvas.drawRoundRect(workRect, corner, corner, outlinePaint)

        // Top crisp banknote
        workRect.set(-halfW, -halfH, halfW, halfH)
        fillPaint.color = primaryArgb
        canvas.drawRoundRect(workRect, corner, corner, fillPaint)
        canvas.drawRoundRect(workRect, corner, corner, outlinePaint)

        // Crisp inner note border
        innerRect.set(-halfW * 0.78f, -halfH * 0.68f, halfW * 0.78f, halfH * 0.68f)
        detailStrokePaint.color = 0xFFD9FFE9.toInt()
        detailStrokePaint.strokeWidth = (r * 0.09f).coerceAtLeast(1f)
        canvas.drawRoundRect(innerRect, corner * 0.5f, corner * 0.5f, detailStrokePaint)

        // Gold currency strap around center
        accentFillPaint.color = accentArgb
        workRect.set(-halfW * 0.24f, -halfH * 1.02f, halfW * 0.24f, halfH * 1.02f)
        canvas.drawRect(workRect, accentFillPaint)
        canvas.drawRect(workRect, outlinePaint)

        symbolTextPaint.color = 0xFF0A4A28.toInt()
        symbolTextPaint.textSize = r * 0.80f
        val textOffset = (symbolTextPaint.descent() + symbolTextPaint.ascent()) * 0.5f
        canvas.drawText("$", 0f, -textOffset, symbolTextPaint)

        canvas.restore()
    }

    private fun drawCashStack(
        canvas: Canvas,
        sx: Float,
        sy: Float,
        r: Float,
        rotationRad: Float,
        primaryArgb: Int,
        secondaryArgb: Int,
        accentArgb: Int,
        drawShadow: Boolean,
    ) {
        canvas.save()
        canvas.translate(sx, sy)
        canvas.rotate(Math.toDegrees(rotationRad.toDouble()).toFloat() * 0.65f)

        val halfW = r * 1.24f
        val halfH = r * 0.74f
        val corner = r * 0.18f

        if (drawShadow) {
            workRect.set(-halfW, -halfH + r * 0.30f, halfW, halfH + r * 0.30f)
            canvas.drawRoundRect(workRect, corner, corner, shadowPaint)
        }

        // Bottom 3D stack brick
        for (layer in 2 downTo 1) {
            val dy = layer * r * 0.16f
            workRect.set(-halfW, -halfH + dy, halfW, halfH + dy)
            fillPaint.color = if (layer == 2) 0xFF0A4D2B.toInt() else secondaryArgb
            canvas.drawRoundRect(workRect, corner, corner, fillPaint)
            canvas.drawRoundRect(workRect, corner, corner, outlinePaint)
        }

        // Top face
        workRect.set(-halfW, -halfH - r * 0.08f, halfW, halfH - r * 0.08f)
        fillPaint.color = primaryArgb
        canvas.drawRoundRect(workRect, corner, corner, fillPaint)
        canvas.drawRoundRect(workRect, corner, corner, outlinePaint)

        // Bright double currency straps across the brick
        accentFillPaint.color = accentArgb
        workRect.set(-halfW * 0.52f, -halfH - r * 0.09f, -halfW * 0.22f, halfH + r * 0.24f)
        canvas.drawRect(workRect, accentFillPaint)
        canvas.drawRect(workRect, outlinePaint)

        workRect.set(halfW * 0.22f, -halfH - r * 0.09f, halfW * 0.52f, halfH + r * 0.24f)
        canvas.drawRect(workRect, accentFillPaint)
        canvas.drawRect(workRect, outlinePaint)

        // Center seal
        fillPaint.color = 0xFFE8FFF2.toInt()
        canvas.drawCircle(0f, -r * 0.08f, r * 0.34f, fillPaint)
        symbolTextPaint.color = 0xFF0A522D.toInt()
        symbolTextPaint.textSize = r * 0.56f
        val textOffset = (symbolTextPaint.descent() + symbolTextPaint.ascent()) * 0.5f
        canvas.drawText("$", 0f, -r * 0.08f - textOffset, symbolTextPaint)

        canvas.restore()
    }

    private fun drawMoneyBag(
        canvas: Canvas,
        sx: Float,
        sy: Float,
        r: Float,
        primaryArgb: Int,
        secondaryArgb: Int,
        accentArgb: Int,
        drawShadow: Boolean,
    ) {
        if (drawShadow) {
            canvas.drawOval(
                sx - r * 0.88f,
                sy + r * 0.10f,
                sx + r * 0.88f,
                sy + r * 1.05f,
                shadowPaint,
            )
        }

        // Tied top ruffle
        workPath.reset()
        workPath.moveTo(sx - r * 0.30f, sy - r * 0.42f)
        workPath.lineTo(sx - r * 0.44f, sy - r * 0.88f)
        workPath.lineTo(sx - r * 0.12f, sy - r * 0.72f)
        workPath.lineTo(sx, sy - r * 0.94f)
        workPath.lineTo(sx + r * 0.14f, sy - r * 0.72f)
        workPath.lineTo(sx + r * 0.44f, sy - r * 0.88f)
        workPath.lineTo(sx + r * 0.30f, sy - r * 0.42f)
        workPath.close()
        fillPaint.color = secondaryArgb
        canvas.drawPath(workPath, fillPaint)
        canvas.drawPath(workPath, outlinePaint)

        // Plump sack belly
        workRect.set(sx - r * 0.86f, sy - r * 0.46f, sx + r * 0.86f, sy + r * 0.92f)
        fillPaint.color = primaryArgb
        canvas.drawRoundRect(workRect, r * 0.76f, r * 0.72f, fillPaint)
        canvas.drawRoundRect(workRect, r * 0.76f, r * 0.72f, outlinePaint)

        // Rope/gold tie cinch
        workRect.set(sx - r * 0.38f, sy - r * 0.50f, sx + r * 0.38f, sy - r * 0.32f)
        accentFillPaint.color = 0xFFFFCA28.toInt()
        canvas.drawRoundRect(workRect, r * 0.10f, r * 0.10f, accentFillPaint)
        canvas.drawRoundRect(workRect, r * 0.10f, r * 0.10f, outlinePaint)

        // Emerald medallion badge on bag belly
        fillPaint.color = accentArgb
        canvas.drawCircle(sx, sy + r * 0.24f, r * 0.42f, fillPaint)
        canvas.drawCircle(sx, sy + r * 0.24f, r * 0.42f, outlinePaint)

        symbolTextPaint.color = 0xFF042915.toInt()
        symbolTextPaint.textSize = r * 0.66f
        val textOffset = (symbolTextPaint.descent() + symbolTextPaint.ascent()) * 0.5f
        canvas.drawText("$", sx, sy + r * 0.24f - textOffset, symbolTextPaint)
    }

    private fun drawGoldBar(
        canvas: Canvas,
        sx: Float,
        sy: Float,
        r: Float,
        rotationRad: Float,
        primaryArgb: Int,
        secondaryArgb: Int,
        accentArgb: Int,
        phase: Float,
        drawShadow: Boolean,
    ) {
        canvas.save()
        canvas.translate(sx, sy)
        canvas.rotate(Math.toDegrees(rotationRad.toDouble()).toFloat() * 0.5f)

        val w = r * 1.30f
        val h = r * 0.68f

        if (drawShadow) {
            workRect.set(-w * 1.02f, -h * 0.55f + r * 0.28f, w * 1.02f, h * 0.85f + r * 0.28f)
            canvas.drawRoundRect(workRect, r * 0.18f, r * 0.18f, shadowPaint)
        }

        // Base 3D ingot trapezoid body
        workPath.reset()
        workPath.moveTo(-w * 0.88f, -h * 0.68f)
        workPath.lineTo(w * 0.88f, -h * 0.68f)
        workPath.lineTo(w * 1.04f, h * 0.72f)
        workPath.lineTo(-w * 1.04f, h * 0.72f)
        workPath.close()
        fillPaint.color = secondaryArgb
        canvas.drawPath(workPath, fillPaint)
        canvas.drawPath(workPath, outlinePaint)

        // Bright gleaming top face
        workPath.reset()
        workPath.moveTo(-w * 0.82f, -h * 0.62f)
        workPath.lineTo(w * 0.82f, -h * 0.62f)
        workPath.lineTo(w * 0.68f, h * 0.28f)
        workPath.lineTo(-w * 0.68f, h * 0.28f)
        workPath.close()
        fillPaint.color = primaryArgb
        canvas.drawPath(workPath, fillPaint)
        canvas.drawPath(workPath, outlinePaint)

        // Inner bevel & animated shine strip
        fillPaint.color = accentArgb
        val shineAlpha = (140 + 95 * sin(phase * 3.0f)).toInt().coerceIn(70, 240)
        fillPaint.alpha = shineAlpha
        workPath.reset()
        workPath.moveTo(-w * 0.52f, -h * 0.52f)
        workPath.lineTo(-w * 0.18f, -h * 0.52f)
        workPath.lineTo(-w * 0.36f, h * 0.20f)
        workPath.lineTo(-w * 0.64f, h * 0.20f)
        workPath.close()
        canvas.drawPath(workPath, fillPaint)
        fillPaint.alpha = 255

        symbolTextPaint.color = 0xFF704200.toInt()
        symbolTextPaint.textSize = r * 0.54f
        val textOffset = (symbolTextPaint.descent() + symbolTextPaint.ascent()) * 0.5f
        canvas.drawText("GOLD", 0f, -h * 0.16f - textOffset, symbolTextPaint)

        canvas.restore()
    }

    private fun withAlpha(argb: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(argb), Color.green(argb), Color.blue(argb))
}
