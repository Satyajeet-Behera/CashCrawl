package com.example.game.entities

import com.example.game.ai.NPCDifficulty
import com.example.game.ai.NPCMode
import com.example.game.ai.NPCPersonality
import com.example.game.ai.NPCState
import com.example.input.BoostController

/**
 * Wraps an autonomous NPC [WormEntity] with its assigned [NPCPersonality], [NPCDifficulty],
 * independent [NPCState], and fair [BoostController] integration.
 */
class NPCWormEntity(
    val worm: WormEntity,
    var personality: NPCPersonality,
    var difficulty: NPCDifficulty = NPCDifficulty.NORMAL,
    seed: Long = worm.ownerId * 7919L + 17L,
    val initialWeight: Long = worm.weight,
) {
    val ownerId: Long get() = worm.ownerId
    val isAlive: Boolean get() = worm.isAlive
    val aiState: NPCState = NPCState(seed = seed, initialHeadingRadians = worm.headingRadians)
    val boostController: BoostController = BoostController()

    val currentMode: NPCMode get() = aiState.currentMode

    fun resetAt(
        startX: Float,
        startY: Float,
        startHeadingRadians: Float,
        weight: Long = initialWeight,
        initialDecisionDelaySeconds: Float = 0f,
    ) {
        worm.reset(
            startX = startX,
            startY = startY,
            startHeadingRadians = startHeadingRadians,
            initialWeight = weight,
        )
        worm.maxTurnRateRadPerSec = personality.traits.turnRateRadPerSec
        boostController.resetWormBoost(worm)
        aiState.reset(
            initialHeadingRadians = startHeadingRadians,
            startX = startX,
            startY = startY,
            initialCooldown = initialDecisionDelaySeconds,
        )
    }

    fun deactivateAfterElimination() {
        worm.eliminate()
        boostController.resetWormBoost(worm)
        aiState.wantsBoost = false
        aiState.clearThreatMemory()
    }
}
