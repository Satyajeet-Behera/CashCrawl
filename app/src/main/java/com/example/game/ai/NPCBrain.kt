package com.example.game.ai

import com.example.game.ai.decision.BehaviourEvaluator
import com.example.game.ai.perception.NPCPerception
import com.example.game.ai.steering.BoundaryAvoidance
import com.example.game.core.GameConstants
import com.example.game.entities.NPCWormEntity
import com.example.game.entities.WormEntity
import com.example.game.money.MoneySpawnManager
import com.example.game.world.WorldRegionManager

/**
 * Coordinates local perception, utility scoring, personality behaviours, and predictive steering
 * for a single [NPCWormEntity] on staggered decision intervals so the worm moves continuously.
 */
class NPCBrain(
    private val perception: NPCPerception = NPCPerception(),
    private val evaluator: BehaviourEvaluator = BehaviourEvaluator(),
    private val boundaryAvoidance: BoundaryAvoidance = BoundaryAvoidance(),
) {
    private val decisionOutput = NPCDecisionOutput()

    fun tickBrain(
        npc: NPCWormEntity,
        dtSeconds: Float,
        allWorms: List<WormEntity>,
        spawnManager: MoneySpawnManager,
        regionManager: WorldRegionManager,
        worldWidth: Float = GameConstants.WORLD_WIDTH,
        worldHeight: Float = GameConstants.WORLD_HEIGHT,
        boundaryInset: Float = GameConstants.BOUNDARY_COLLISION_INSET,
        forceImmediateDecision: Boolean = false,
    ) {
        val worm = npc.worm
        if (!worm.isAlive) return

        val state = npc.aiState
        state.decayTimers(dtSeconds)

        // Ultra-cheap O(1) perimeter reflex check between staggered full AI ticks
        val nearBoundaryEmergency = isNearBoundaryEmergency(
            worm = worm,
            worldWidth = worldWidth,
            worldHeight = worldHeight,
            boundaryInset = boundaryInset,
        )

        if (forceImmediateDecision || state.decisionCooldownSeconds <= 0f || nearBoundaryEmergency) {
            perception.perceive(
                npc = npc,
                allWorms = allWorms,
                spawnManager = spawnManager,
                worldWidth = worldWidth,
                worldHeight = worldHeight,
                boundaryInset = boundaryInset,
            )

            evaluator.evaluateDecision(
                npc = npc,
                perception = perception,
                regionManager = regionManager,
                worldWidth = worldWidth,
                worldHeight = worldHeight,
                boundaryInset = boundaryInset,
                outDecision = decisionOutput,
            )

            val previousMode = state.currentMode
            state.currentMode = decisionOutput.mode
            state.desiredHeadingRadians = decisionOutput.desiredHeadingRadians
            state.wantsBoost = decisionOutput.wantsBoost
            state.targetX = decisionOutput.targetX
            state.targetY = decisionOutput.targetY
            state.decisionCycleCount++

            if (previousMode != decisionOutput.mode) {
                state.modeHoldTimerSeconds = 0.45f
            }

            // Compute next staggered decision interval
            val traits = npc.personality.traits
            val jitter = (state.rng.nextFloat() * 2f - 1f) * traits.decisionJitterSeconds
            val baseInterval = (traits.baseDecisionIntervalSeconds * npc.difficulty.decisionIntervalMultiplier + jitter)
                .coerceIn(0.12f, 0.65f)
            state.decisionCooldownSeconds = if (nearBoundaryEmergency) {
                minOf(baseInterval, 0.14f)
            } else {
                baseInterval
            }
        } else {
            // Between full AI ticks, smoothly maintain safe inward boundary heading without stopping movement
            state.desiredHeadingRadians = boundaryAvoidance.computeSafeInwardHeading(
                worm = worm,
                desiredHeadingRadians = state.desiredHeadingRadians,
                worldWidth = worldWidth,
                worldHeight = worldHeight,
                boundaryInset = boundaryInset,
            )
        }
    }

    private fun isNearBoundaryEmergency(
        worm: WormEntity,
        worldWidth: Float,
        worldHeight: Float,
        boundaryInset: Float,
    ): Boolean {
        val warnEdge = boundaryInset + worm.headRadius + 190f
        return worm.headX <= warnEdge ||
            worm.headX >= worldWidth - warnEdge ||
            worm.headY <= warnEdge ||
            worm.headY >= worldHeight - warnEdge
    }
}
