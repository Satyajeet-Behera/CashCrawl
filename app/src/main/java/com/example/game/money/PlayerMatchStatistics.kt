package com.example.game.money

import com.example.game.core.GameConstants

/**
 * Immutable snapshot of the player's current gameplay session statistics.
 * Kept strictly separate from persistent [com.example.data.PlayerPreferences.goldCoins].
 */
data class MatchStatsSnapshot(
    val totalCashCollected: Long = 0L,
    val totalGrowthValue: Long = 0L,
    val currentWeight: Long = GameConstants.INITIAL_WORM_WEIGHT,
    val collectedObjectCount: Int = 0,
    val goldCoinsCollected: Int = 0,
    val highestWeightReached: Long = GameConstants.INITIAL_WORM_WEIGHT,
    val targetZoom: Float = GameConstants.SMALL_WORM_ZOOM,
)

/**
 * Future-ready boundary separating session gameplay performance from persistent wardrobe gold coin rewards.
 */
interface MatchRewardConverter {
    fun computePersistentGoldReward(stats: MatchStatsSnapshot): Int
}

/**
 * Tracks live match statistics inside the game engine without coupling to Compose UI state.
 */
class PlayerMatchStatistics(
    private var initialWeight: Long = GameConstants.INITIAL_WORM_WEIGHT,
) {
    var totalCashCollected: Long = 0L
        private set
    var totalGrowthValue: Long = 0L
        private set
    var currentWeight: Long = initialWeight
        private set
    var collectedObjectCount: Int = 0
        private set
    var goldCoinsCollected: Int = 0
        private set
    var highestWeightReached: Long = initialWeight
        private set

    fun reset(baseWeight: Long = initialWeight) {
        initialWeight = baseWeight
        totalCashCollected = 0L
        totalGrowthValue = 0L
        currentWeight = baseWeight
        collectedObjectCount = 0
        goldCoinsCollected = 0
        highestWeightReached = baseWeight
    }

    fun recordPickup(definition: MoneyPickupDefinition, updatedWormWeight: Long) {
        totalCashCollected += definition.cashValue
        totalGrowthValue += definition.growthValue.toLong()
        collectedObjectCount++
        if (definition.type == MoneyPickupType.GOLD_COIN) {
            goldCoinsCollected++
        }
        currentWeight = updatedWormWeight
        if (currentWeight > highestWeightReached) {
            highestWeightReached = currentWeight
        }
    }

    fun syncCurrentWeight(updatedWormWeight: Long) {
        currentWeight = updatedWormWeight
        if (currentWeight > highestWeightReached) {
            highestWeightReached = currentWeight
        }
    }

    fun snapshot(targetZoom: Float = GameConstants.SMALL_WORM_ZOOM): MatchStatsSnapshot =
        MatchStatsSnapshot(
            totalCashCollected = totalCashCollected,
            totalGrowthValue = totalGrowthValue,
            currentWeight = currentWeight,
            collectedObjectCount = collectedObjectCount,
            goldCoinsCollected = goldCoinsCollected,
            highestWeightReached = highestWeightReached,
            targetZoom = targetZoom,
        )
}
