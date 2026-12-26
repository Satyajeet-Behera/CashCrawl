package com.example.game.ai.behaviours

import com.example.game.ai.NPCMode
import com.example.game.ai.decision.SelectedOpponentTarget
import com.example.game.ai.decision.SelectedPickupTarget
import com.example.game.ai.decision.UtilityScores
import com.example.game.ai.perception.NPCPerception
import com.example.game.entities.NPCWormEntity

/**
 * Personality A — THE COLLECTOR:
 * Maximizes cash income and growth, chases high-value pickups, upgrades targets opportunistically,
 * and avoids risky combat unless cornered.
 */
class CollectorBehaviour : NPCBehaviour {
    override fun adjustUtilities(
        npc: NPCWormEntity,
        perception: NPCPerception,
        pickupTarget: SelectedPickupTarget,
        opponentTarget: SelectedOpponentTarget,
        scores: UtilityScores,
    ) {
        if (pickupTarget.found) {
            val highValueBoost = if (pickupTarget.cashValue >= 25L) 1.32f else 1.15f
            scores.seekCash *= highValueBoost
        }
        scores.attackIntercept *= 0.45f
        scores.trapManeuver *= 0.35f
        if (pickupTarget.found && pickupTarget.dangerNearPickup > 0.7f) {
            scores.evadeThreat += 0.35f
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
        // Burst briefly only for high-value loot stacks/bags/bars or contested dropped treasure
        if (mode == NPCMode.SEEK_CASH && pickupTarget.found && npc.difficulty.boostWillingness >= 0.45f) {
            return (pickupTarget.cashValue >= 40L || pickupTarget.isDroppedLoot) &&
                perception.environment.opponentCount > 0 &&
                perception.threatAssessment.boundaryDanger < 0.3f
        }
        return false
    }
}
