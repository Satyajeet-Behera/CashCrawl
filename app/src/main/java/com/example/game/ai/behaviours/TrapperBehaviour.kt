package com.example.game.ai.behaviours

import com.example.game.ai.NPCMode
import com.example.game.ai.decision.SelectedOpponentTarget
import com.example.game.ai.decision.SelectedPickupTarget
import com.example.game.ai.decision.UtilityScores
import com.example.game.ai.perception.NPCPerception
import com.example.game.entities.NPCWormEntity

/**
 * Personality D — THE TRAPPER:
 * Uses curved flanking paths to cut off opponent escape lanes and guide enemies across its body,
 * while ensuring enough open space so it never boxes itself in.
 */
class TrapperBehaviour : NPCBehaviour {
    override fun adjustUtilities(
        npc: NPCWormEntity,
        perception: NPCPerception,
        pickupTarget: SelectedPickupTarget,
        opponentTarget: SelectedOpponentTarget,
        scores: UtilityScores,
    ) {
        if (opponentTarget.found &&
            perception.threatAssessment.availableOpenSpaceRatio >= 0.48f &&
            npc.worm.segmentCount >= 18
        ) {
            scores.trapManeuver = (scores.trapManeuver * 1.35f) + 0.22f
            scores.attackIntercept *= 0.65f
        } else {
            // Pull back and recover mass/space when boxed in or short
            scores.trapManeuver *= 0.45f
            scores.evadeThreat += 0.25f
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
        if (mode == NPCMode.EVADE_THREAT && perception.threatAssessment.overallDanger > 0.65f) {
            return true
        }
        if (mode == NPCMode.TRAP_MANEUVER &&
            opponentTarget.found &&
            opponentTarget.shouldBoostForIntercept &&
            perception.threatAssessment.availableOpenSpaceRatio >= 0.52f &&
            npc.difficulty.boostWillingness >= 0.50f
        ) {
            return true
        }
        return false
    }
}
