package com.example.game.entities

import com.example.game.core.WormGrowthConfig
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Converts collected money growth values AND boost mass consumption into progressive, smooth
 * worm length and body radius changes for any worm entity (player or NPC).
 * Enforces a hard minimum permitted length ([WormGrowthConfig.minSegments]) and weight floor.
 */
class WormGrowthSystem(
    var config: WormGrowthConfig = WormGrowthConfig(),
) {
    fun reset(worm: WormEntity, initialWeight: Long = config.initialWeight) {
        val baseDelta = (initialWeight - config.initialWeight).toFloat()
        worm.growthValueTarget = baseDelta
        worm.growthValueSmoothed = baseDelta
        worm.weight = initialWeight
        applyGrowthToWorm(worm, baseDelta)
    }

    /**
     * Adds collected growth immediately to the worm's official weight while queuing smooth visual
     * length extension via [WormEntity.growthValueSmoothed].
     */
    fun addGrowth(worm: WormEntity, growthDelta: Float) {
        if (!worm.isAlive || growthDelta <= 0f) return
        worm.growthValueTarget += growthDelta
        worm.weight = config.initialWeight + worm.growthValueTarget.roundToInt().toLong()
    }

    /**
     * Gradually consumes worm mass while boosting. Returns true while the worm remains strictly
     * above [minWeight], or false once the worm reaches the minimum boost threshold.
     */
    fun consumeBoostMass(
        worm: WormEntity,
        massDelta: Float,
        minWeight: Long = config.minWeightForBoost,
    ): Boolean {
        if (!worm.isAlive || massDelta <= 0f) return worm.weight > minWeight
        val minGrowthDelta = (minWeight - config.initialWeight).toFloat()
        if (worm.growthValueTarget <= minGrowthDelta) {
            worm.growthValueTarget = minGrowthDelta
            worm.weight = minWeight
            return false
        }
        val nextTarget = (worm.growthValueTarget - massDelta).coerceAtLeast(minGrowthDelta)
        worm.growthValueTarget = nextTarget
        worm.weight = (config.initialWeight + nextTarget.roundToInt().toLong()).coerceAtLeast(minWeight)
        return worm.weight > minWeight
    }

    /**
     * Smoothly interpolates visual body length toward [WormEntity.growthValueTarget] (both growing
     * after pickups and gently shrinking while boosting) without interrupting forward movement.
     */
    fun update(worm: WormEntity, dtSeconds: Float) {
        if (!worm.isAlive || dtSeconds <= 0f) return
        val diff = worm.growthValueTarget - worm.growthValueSmoothed
        if (abs(diff) > 0.0001f) {
            val rate = max(config.growthMinRatePerSec, abs(diff) * config.growthSmoothRatePerSec)
            val step = rate * dtSeconds
            worm.growthValueSmoothed = if (abs(diff) <= step) {
                worm.growthValueTarget
            } else {
                worm.growthValueSmoothed + kotlin.math.sign(diff) * step
            }
        }
        applyGrowthToWorm(worm, worm.growthValueSmoothed)
    }

    /**
     * Debug/dev helper matching pause-menu zoom inspection.
     */
    fun setSimulatedGrowthFactor(worm: WormEntity, factor: Float) {
        val clamped = factor.coerceIn(0f, 1f)
        val simulatedGrowth = clamped * clamped * config.growthValueForFullScale
        worm.growthValueTarget = simulatedGrowth
        worm.growthValueSmoothed = simulatedGrowth
        worm.weight = config.initialWeight + simulatedGrowth.roundToInt().toLong()
        val segSpan = (config.maxSegments - config.initialSegments).coerceAtLeast(0)
        val targetSegments = config.initialSegments + (segSpan * clamped).roundToInt()
        worm.applyGrowthState(
            growthFactor = clamped,
            targetSegmentCount = targetSegments,
        )
    }

    fun computeNormalizedGrowthFactor(growthValue: Float): Float {
        if (growthValue <= 0f) return 0f
        val ratio = (growthValue / config.growthValueForFullScale).coerceIn(0f, 1f)
        return sqrt(ratio).coerceIn(0f, 1f)
    }

    private fun applyGrowthToWorm(worm: WormEntity, smoothedGrowthValue: Float) {
        if (smoothedGrowthValue >= 0f) {
            val normalized = computeNormalizedGrowthFactor(smoothedGrowthValue)
            val segSpan = (config.maxSegments - config.initialSegments).coerceAtLeast(0)
            val targetSegments = config.initialSegments + (segSpan * normalized).roundToInt()
            worm.applyGrowthState(
                growthFactor = normalized,
                targetSegmentCount = targetSegments,
            )
        } else {
            // Smoothly shrink from initialSegments down toward minSegments (never below minSegments)
            val maxDrop = (config.initialWeight - config.minWeightForBoost).coerceAtLeast(1L).toFloat()
            val shrinkRatio = (-smoothedGrowthValue / maxDrop).coerceIn(0f, 1f)
            val dropSegments = (config.initialSegments - config.minSegments).coerceAtLeast(0)
            val targetSegments = (config.initialSegments - (dropSegments * shrinkRatio).roundToInt())
                .coerceAtLeast(config.minSegments)
            val radiusScale = 1f - shrinkRatio * 0.06f
            worm.applyGrowthState(
                growthFactor = 0f,
                targetSegmentCount = targetSegments,
                radiusScaleMultiplier = radiusScale,
            )
        }
    }
}
