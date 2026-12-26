package com.example.input

import com.example.game.entities.WormEntity
import com.example.game.rendering.Camera2D
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Converts screen-space touch targets anywhere on the viewport into smooth world-space
 * directional steering relative to the player worm's head.
 * Never stops forward motion when the player lifts their finger.
 */
class SteeringController(
    private val minTargetDeadzoneWorld: Float = 16f,
) {
    fun applySteering(
        worm: WormEntity,
        camera: Camera2D,
        input: InputSnapshot,
    ) {
        if (!worm.isAlive || !input.hasSteeringTarget) {
            worm.setSteeringInput(active = false, angleRadians = worm.headingRadians)
            return
        }

        val targetWorldX = camera.screenToWorldX(input.steeringScreenX)
        val targetWorldY = camera.screenToWorldY(input.steeringScreenY)
        val dx = targetWorldX - worm.headX
        val dy = targetWorldY - worm.headY
        val dist = hypot(dx, dy)

        if (dist <= minTargetDeadzoneWorld) {
            // Finger sits right over the worm head: hold current heading without spinning
            worm.setSteeringInput(active = false, angleRadians = worm.headingRadians)
            return
        }

        val desiredAngle = atan2(dy, dx)
        worm.setSteeringInput(active = true, angleRadians = desiredAngle)
    }
}
