package com.example.game.ai.decision

import com.example.game.ai.NPCDecisionOutput
import com.example.game.ai.NPCMode
import com.example.game.ai.NPCPersonality
import com.example.game.ai.behaviours.AggressorBehaviour
import com.example.game.ai.behaviours.CollectorBehaviour
import com.example.game.ai.behaviours.DefenderBehaviour
import com.example.game.ai.behaviours.ExplorerBehaviour
import com.example.game.ai.behaviours.NPCBehaviour
import com.example.game.ai.behaviours.OpportunistBehaviour
import com.example.game.ai.behaviours.StrategistBehaviour
import com.example.game.ai.behaviours.TrapperBehaviour
import com.example.game.ai.perception.NPCPerception
import com.example.game.ai.steering.NPCSteering
import com.example.game.entities.NPCWormEntity
import com.example.game.world.WorldRegionManager

/**
 * Evaluates and dispatches decisions to the NPC's dedicated [NPCBehaviour] implementation,
 * while applying mode-switching hysteresis to avoid oscillating decisions.
 */
class BehaviourEvaluator(
    private val targetSelector: TargetSelector = TargetSelector(),
    private val utilityAI: UtilityAI = UtilityAI(),
    private val npcSteering: NPCSteering = NPCSteering(),
) {
    private val pickupTarget = SelectedPickupTarget()
    private val opponentTarget = SelectedOpponentTarget()
    private val utilityScores = UtilityScores()

    private val collectorBehaviour = CollectorBehaviour()
    private val aggressorBehaviour = AggressorBehaviour()
    private val defenderBehaviour = DefenderBehaviour()
    private val trapperBehaviour = TrapperBehaviour()
    private val opportunistBehaviour = OpportunistBehaviour()
    private val explorerBehaviour = ExplorerBehaviour()
    private val strategistBehaviour = StrategistBehaviour()

    fun behaviourFor(personality: NPCPersonality): NPCBehaviour = when (personality) {
        NPCPersonality.COLLECTOR -> collectorBehaviour
        NPCPersonality.AGGRESSOR -> aggressorBehaviour
        NPCPersonality.DEFENDER -> defenderBehaviour
        NPCPersonality.TRAPPER -> trapperBehaviour
        NPCPersonality.OPPORTUNIST -> opportunistBehaviour
        NPCPersonality.EXPLORER -> explorerBehaviour
        NPCPersonality.STRATEGIST -> strategistBehaviour
    }

    fun evaluateDecision(
        npc: NPCWormEntity,
        perception: NPCPerception,
        regionManager: WorldRegionManager,
        worldWidth: Float,
        worldHeight: Float,
        boundaryInset: Float,
        outDecision: NPCDecisionOutput,
    ) {
        targetSelector.selectBestPickup(
            npc = npc,
            env = perception.environment,
            worldWidth = worldWidth,
            worldHeight = worldHeight,
            boundaryInset = boundaryInset,
            outTarget = pickupTarget,
        )
        targetSelector.selectBestOpponentTarget(
            npc = npc,
            env = perception.environment,
            worldWidth = worldWidth,
            worldHeight = worldHeight,
            boundaryInset = boundaryInset,
            outTarget = opponentTarget,
        )
        utilityAI.computeUtilities(
            npc = npc,
            threat = perception.threatAssessment,
            pickupTarget = pickupTarget,
            opponentTarget = opponentTarget,
            outScores = utilityScores,
        )

        val behaviour = behaviourFor(npc.personality)
        behaviour.adjustUtilities(
            npc = npc,
            perception = perception,
            pickupTarget = pickupTarget,
            opponentTarget = opponentTarget,
            scores = utilityScores,
        )

        // Apply slight mode-hold hysteresis unless danger urgently requires switching
        var chosenMode = utilityScores.bestMode()
        val currentMode = npc.aiState.currentMode
        if (chosenMode != NPCMode.AVOID_BOUNDARY &&
            chosenMode != NPCMode.EVADE_THREAT &&
            npc.aiState.modeHoldTimerSeconds > 0f &&
            currentMode != NPCMode.AVOID_BOUNDARY &&
            currentMode != NPCMode.EVADE_THREAT
        ) {
            val currentScore = utilityScores.scoreFor(currentMode)
            val candidateScore = utilityScores.scoreFor(chosenMode)
            if (candidateScore < currentScore * 1.18f) {
                chosenMode = currentMode
            }
        }

        val wantsBoost = behaviour.decideBoost(
            npc = npc,
            mode = chosenMode,
            perception = perception,
            pickupTarget = pickupTarget,
            opponentTarget = opponentTarget,
        )

        npcSteering.computeSteering(
            npc = npc,
            mode = chosenMode,
            perception = perception,
            pickupTarget = pickupTarget,
            opponentTarget = opponentTarget,
            regionManager = regionManager,
            worldWidth = worldWidth,
            worldHeight = worldHeight,
            boundaryInset = boundaryInset,
            wantsBoost = wantsBoost,
            utilityScore = utilityScores.scoreFor(chosenMode),
            outDecision = outDecision,
        )
    }
}
