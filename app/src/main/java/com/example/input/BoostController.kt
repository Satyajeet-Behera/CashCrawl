package com.example.input

import com.example.game.core.BoostConfig
import com.example.game.entities.WormEntity
import com.example.game.entities.WormGrowthSystem

/**
 * Result of updating boost speed & mass consumption for one simulation step.
 */
enum class BoostTransitionEvent {
    NONE,
    STARTED,
    STOPPED,
}

/**
 * Manages two-finger boost speed acceleration, smooth deceleration, gradual mass consumption,
 * and automatic cutoff when reaching the worm's minimum permitted weight/length.
 */
class BoostController(
    var config: BoostConfig = BoostConfig(),
) {
    fun resetWormBoost(worm: WormEntity) {
        worm.isBoosting = false
        worm.boostBlend = 0f
        worm.speed = config.baseSpeed
    }

    fun updateBoost(
        worm: WormEntity,
        boostRequested: Boolean,
        growthSystem: WormGrowthSystem,
        dtSeconds: Float,
    ): BoostTransitionEvent {
        if (!worm.isAlive || dtSeconds <= 0f) {
            val wasBoosting = worm.isBoosting
            worm.isBoosting = false
            worm.boostBlend = 0f
            worm.speed = if (worm.isAlive) config.baseSpeed else 0f
            return if (wasBoosting) BoostTransitionEvent.STOPPED else BoostTransitionEvent.NONE
        }

        val wasBoosting = worm.isBoosting
        val hasEnoughMass = worm.weight > config.minBoostWeight
        var activeNow = boostRequested && hasEnoughMass

        if (activeNow) {
            val massToConsume = config.massConsumptionPerSecond * dtSeconds
            val stillHasMass = growthSystem.consumeBoostMass(
                worm = worm,
                massDelta = massToConsume,
                minWeight = config.minBoostWeight,
            )
            if (!stillHasMass) {
                activeNow = false
            }
        }

        worm.isBoosting = activeNow

        val targetBlend = if (activeNow) 1f else 0f
        val rate = if (activeNow) config.accelerationRate else config.decelerationRate
        val blendAlpha = (rate * dtSeconds).coerceIn(0f, 1f)
        worm.boostBlend = (worm.boostBlend + (targetBlend - worm.boostBlend) * blendAlpha)
            .coerceIn(0f, 1f)

        val boostSpeed = config.baseSpeed * config.boostSpeedMultiplier
        worm.speed = config.baseSpeed + (boostSpeed - config.baseSpeed) * worm.boostBlend

        return when {
            !wasBoosting && activeNow -> BoostTransitionEvent.STARTED
            wasBoosting && !activeNow -> BoostTransitionEvent.STOPPED
            else -> BoostTransitionEvent.NONE
        }
    }
}
