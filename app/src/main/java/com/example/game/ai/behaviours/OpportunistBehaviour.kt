package com.example.game.ai.behaviours

import com.example.game.ai.NPCMode
import com.example.game.ai.decision.SelectedOpponentTarget
import com.example.game.ai.decision.SelectedPickupTarget
import com.example.game.ai.decision.UtilityScores
import com.example.game.ai.perception.NPCPerception
import com.example.game.entities.NPCWormEntity

/**
 * Personality E — THE OPPORTUNIST:
 * Hunts elimination dropped loot and rich pickups in recently cleared lanes, strikes distracted foes
 * only at low personal risk, and prefers easy treasure over prolonged duels.
 */
class OpportunistBehaviour : NPCBehaviour {
    override fun adjustUtilities(
        npc: NPCWormEntity,
        perception: NPCPerception,
        pickupTarget: SelectedPickupTarget,
        opponentTarget: SelectedOpponentTarget,
        scores: UtilityScores,
    ) {
        if (pickupTarget.found && pickupTarget.isDroppedLoot) {
            scores.seekCash = (scores.seekCash * 1.45f) + 0.35f
            scores.attackIntercept *= 0.55f
        }
        if (perception.environment.opponentCount >= 2 && pickupTarget.found) {
            // Let busy rivals fight while grabbing spilled loot
            scores.seekCash += 0.20f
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
        if (mode == NPCMode.EVADE_THREAT && perception.threatAssessment.immediateCollisionImminent) {
            return true
        }
        // Boost aggressively toward contested dropped loot or large bars
        if (mode == NPCMode.SEEK_CASH &&
            pickupTarget.found &&
            (pickupTarget.isDroppedLoot || pickupTarget.cashValue >= 50L) &&
            npc.difficulty.boostWillingness >= 0.40f
        ) {
            return true
        }
        return false
    }
}
