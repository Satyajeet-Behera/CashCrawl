package com.example.game.ai.behaviours

import com.example.game.ai.NPCMode
import com.example.game.ai.decision.SelectedOpponentTarget
import com.example.game.ai.decision.SelectedPickupTarget
import com.example.game.ai.decision.UtilityScores
import com.example.game.ai.perception.NPCPerception
import com.example.game.entities.NPCWormEntity

/**
 * Personality G — THE STRATEGIST:
 * Dynamically shifts between conservative farming when small, balanced growth & control mid-game,
 * and calculated traps/intercepts when holding a size or positional advantage.
 */
class StrategistBehaviour : NPCBehaviour {
    override fun adjustUtilities(
        npc: NPCWormEntity,
        perception: NPCPerception,
        pickupTarget: SelectedPickupTarget,
        opponentTarget: SelectedOpponentTarget,
        scores: UtilityScores,
    ) {
        val currentWeight = npc.worm.weight
        when {
            currentWeight < 160L -> {
                // Early game: prioritize safe rapid mass accumulation
                scores.seekCash *= 1.25f
                scores.attackIntercept *= 0.55f
                scores.trapManeuver *= 0.60f
            }
            currentWeight < 320L -> {
                // Mid game: capitalize on safe drops or favorable cuts
                if (pickupTarget.found && pickupTarget.isDroppedLoot) {
                    scores.seekCash *= 1.22f
                }
            }
            else -> {
                // Heavyweight stage: apply territorial trapping & selective pressure
                if (opponentTarget.found && perception.threatAssessment.availableOpenSpaceRatio > 0.5f) {
                    scores.trapManeuver *= 1.18f
                    scores.attackIntercept *= 1.10f
                }
            }
        }
    }

    override fun decideBoost(
        npc: NPCWormEntity,
        mode: NPCMode,
        perception: NPCPerception,
        pickupTarget: SelectedPickupTarget,
        opponentTarget: SelectedOpponentTarget,
    ): Boolean {
        if (!hasSpareBoostWeight(npc)) return false
        if (mode == NPCMode.EVADE_THREAT && perception.threatAssessment.overallDanger > 0.62f) {
            return true
        }
        if ((mode == NPCMode.ATTACK_INTERCEPT || mode == NPCMode.TRAP_MANEUVER) &&
            opponentTarget.found &&
            opponentTarget.shouldBoostForIntercept &&
            npc.worm.weight >= 165L &&
            npc.difficulty.boostWillingness >= 0.55f
        ) {
            return true
        }
        if (mode == NPCMode.SEEK_CASH &&
            pickupTarget.found &&
            pickupTarget.isDroppedLoot &&
            pickupTarget.cashValue >= 25L &&
            npc.difficulty.boostWillingness >= 0.55f
        ) {
            return true
        }
        return false
    }
}
