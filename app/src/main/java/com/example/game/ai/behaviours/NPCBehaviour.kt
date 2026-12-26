package com.example.game.ai.behaviours

import com.example.game.ai.NPCMode
import com.example.game.ai.decision.SelectedOpponentTarget
import com.example.game.ai.decision.SelectedPickupTarget
import com.example.game.ai.decision.UtilityScores
import com.example.game.ai.perception.NPCPerception
import com.example.game.core.GameConstants
import com.example.game.entities.NPCWormEntity

/**
 * Contract for each of the seven distinct NPC personalities in Cash Crawl.
 * Each personality tailors utility preferences and fair strategic boost usage.
 */
interface NPCBehaviour {
    fun adjustUtilities(
        npc: NPCWormEntity,
        perception: NPCPerception,
        pickupTarget: SelectedPickupTarget,
        opponentTarget: SelectedOpponentTarget,
        scores: UtilityScores,
    )

    fun decideBoost(
        npc: NPCWormEntity,
        mode: NPCMode,
        perception: NPCPerception,
        pickupTarget: SelectedPickupTarget,
        opponentTarget: SelectedOpponentTarget,
    ): Boolean

    fun hasSpareBoostWeight(npc: NPCWormEntity): Boolean {
        val margin = npc.personality.traits.boostReserveWeightMargin
        return npc.worm.weight > GameConstants.MIN_WORM_WEIGHT_FOR_BOOST + margin
    }
}
