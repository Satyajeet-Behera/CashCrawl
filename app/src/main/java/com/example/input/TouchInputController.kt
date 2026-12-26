package com.example.input

import android.view.MotionEvent
import com.example.game.entities.WormEntity
import com.example.game.entities.WormGrowthSystem
import com.example.game.rendering.Camera2D

/**
 * Coordinates multitouch pointer tracking, touch-anywhere directional steering,
 * and two-finger boost input cleanly decoupled from the rendering loop.
 */
class TouchInputController(
    val multiTouchState: MultiTouchState = MultiTouchState(),
    val steeringController: SteeringController = SteeringController(),
    val boostController: BoostController = BoostController(),
) {
    fun onTouchEvent(event: MotionEvent): Boolean =
        multiTouchState.handleMotionEvent(event)

    fun resetInputState() {
        multiTouchState.clearAll()
    }

    fun consumeTouchActivityIfPresent(worm: WormEntity): Boolean =
        multiTouchState.consumeTouchActivityNeeded() ||
            worm.isBoosting ||
            worm.boostBlend > 0.0001f

    fun applyToPlayerWorm(
        worm: WormEntity,
        camera: Camera2D,
        growthSystem: WormGrowthSystem,
        dtSeconds: Float,
        acceptInput: Boolean,
    ): BoostTransitionEvent {
        if (!acceptInput || !worm.isAlive) {
            worm.setSteeringInput(active = false, angleRadians = worm.headingRadians)
            return boostController.updateBoost(
                worm = worm,
                boostRequested = false,
                growthSystem = growthSystem,
                dtSeconds = dtSeconds,
            )
        }

        val snapshot = multiTouchState.currentSnapshot()
        steeringController.applySteering(
            worm = worm,
            camera = camera,
            input = snapshot,
        )
        return boostController.updateBoost(
            worm = worm,
            boostRequested = snapshot.isBoostRequested,
            growthSystem = growthSystem,
            dtSeconds = dtSeconds,
        )
    }
}
