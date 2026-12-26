package com.example.game.match

import com.example.game.core.GameConstants
import com.example.game.leaderboard.LeaderboardEntry
import com.example.game.money.MatchStatsSnapshot

/**
 * Rich match snapshot consumed by Compose HUD and Game Over screens without touching engine internals.
 */
data class MatchStatistics(
    val totalCashCollected: Long = 0L,
    val totalGrowthValue: Long = 0L,
    val currentWeight: Long = GameConstants.INITIAL_WORM_WEIGHT,
    val collectedObjectCount: Int = 0,
    val goldCoinsCollected: Int = 0,
    val highestWeightReached: Long = GameConstants.INITIAL_WORM_WEIGHT,
    val timeSurvivedSeconds: Float = 0f,
    val npcsEliminated: Int = 0,
    val currentRank: Int = 1,
    val totalContenders: Int = 1,
    val isBoostActive: Boolean = false,
    val canBoost: Boolean = true,
    val isMatchOver: Boolean = false,
    val targetZoom: Float = GameConstants.SMALL_WORM_ZOOM,
    val leaderboard: List<LeaderboardEntry> = emptyList(),
) {
    fun toLegacySnapshot(): MatchStatsSnapshot =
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
