package com.example.game.ai.behaviours

import com.example.game.ai.NPCMode
import com.example.game.ai.decision.SelectedOpponentTarget
import com.example.game.ai.decision.SelectedPickupTarget
import com.example.game.ai.decision.UtilityScores
import com.example.game.ai.perception.NPCPerception
import com.example.game.entities.NPCWormEntity

/**
 * Personality F — THE EXPLORER:
 * Roams broadly across less-populated sectors of the 8,000 x 8,000 arena via independent
 * randomized waypoints while collecting valuable money along its route.
 */
class ExplorerBehaviour : NPCBehaviour {
    override fun adjustUtilities(
        npc: NPCWormEntity,
        perception: NPCPerception,
        pickupTarget: SelectedPickupTarget,
        opponentTarget: SelectedOpponentTarget,
        scores: UtilityScores,
    ) {
        scores.explore = (scores.explore * 1.35f) + 0.24f
        // Collect cash opportunistically along the exploration trajectory, avoiding pointless chases
        if (pickupTarget.found && pickupTarget.cashValue < 15L && perception.environment.opponentCount > 0) {
            scores.seekCash *= 0.85f
        }
        scores.attackIntercept *= 0.40f
        scores.trapManeuver *= 0.30f
    }

    override fun decideBoost(
        npc: NPCWormEntity,
        mode: NPCMode,
        perception: NPCPerception,
        pickupTarget: SelectedPickupTarget,
        opponentTarget: SelectedOpponentTarget,
    ): Boolean {
        if (!hasSpareBoostWeight(npc)) return false
        return mode == NPCMode.EVADE_THREAT && perception.threatAssessment.immediateCollisionImminent
    }
}
