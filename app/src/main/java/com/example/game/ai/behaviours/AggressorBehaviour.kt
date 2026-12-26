package com.example.game.ai.behaviours

import com.example.game.ai.NPCMode
import com.example.game.ai.decision.SelectedOpponentTarget
import com.example.game.ai.decision.SelectedPickupTarget
import com.example.game.ai.decision.UtilityScores
import com.example.game.ai.perception.NPCPerception
import com.example.game.entities.NPCWormEntity

/**
 * Personality B — THE AGGRESSOR:
 * Actively looks for vulnerable nearby worms to cut off or intercept, while avoiding reckless
 * head-on charges into larger worms and retreating cleanly if boxed in.
 */
class AggressorBehaviour : NPCBehaviour {
    override fun adjustUtilities(
        npc: NPCWormEntity,
        perception: NPCPerception,
        pickupTarget: SelectedPickupTarget,
        opponentTarget: SelectedOpponentTarget,
        scores: UtilityScores,
    ) {
        if (opponentTarget.found) {
            scores.attackIntercept = (scores.attackIntercept * 1.28f) + 0.18f
        }
        if (perception.threatAssessment.availableOpenSpaceRatio < 0.45f ||
            perception.threatAssessment.opponentDanger > 0.78f
        ) {
            scores.attackIntercept *= 0.45f
            scores.evadeThreat += 0.45f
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
        if (mode == NPCMode.EVADE_THREAT && perception.threatAssessment.overallDanger > 0.68f) {
            return true
        }
        if (mode == NPCMode.ATTACK_INTERCEPT && opponentTarget.found) {
            return opponentTarget.shouldBoostForIntercept &&
                npc.difficulty.boostWillingness >= 0.40f &&
                perception.threatAssessment.boundaryDanger < 0.35f
        }
        return false
    }
}
