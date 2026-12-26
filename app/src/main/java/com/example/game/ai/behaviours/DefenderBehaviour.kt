package com.example.game.ai.behaviours

import com.example.game.ai.NPCMode
import com.example.game.ai.decision.SelectedOpponentTarget
import com.example.game.ai.decision.SelectedPickupTarget
import com.example.game.ai.decision.UtilityScores
import com.example.game.ai.perception.NPCPerception
import com.example.game.entities.NPCWormEntity

/**
 * Personality C — THE DEFENDER:
 * Maximizes survival duration by steering early around larger opponents, avoiding congested traps,
 * and choosing low-risk money routes.
 */
class DefenderBehaviour : NPCBehaviour {
    override fun adjustUtilities(
        npc: NPCWormEntity,
        perception: NPCPerception,
        pickupTarget: SelectedPickupTarget,
        opponentTarget: SelectedOpponentTarget,
        scores: UtilityScores,
    ) {
        scores.attackIntercept *= 0.15f
        scores.trapManeuver *= 0.15f
        if (perception.threatAssessment.opponentDanger > 0.28f) {
            scores.evadeThreat += 0.42f
        }
        if (pickupTarget.found && pickupTarget.dangerNearPickup > 0.35f) {
            scores.seekCash *= 0.55f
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
        // Defenders save boost strictly for dodging imminent threats or breaking out of encirclements
        return (mode == NPCMode.EVADE_THREAT && perception.threatAssessment.overallDanger > 0.58f) ||
            perception.threatAssessment.immediateCollisionImminent
    }
}
