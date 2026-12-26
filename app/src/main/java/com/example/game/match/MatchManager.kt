package com.example.game.match

import com.example.game.core.GameConstants
import com.example.game.entities.WormEntity
import com.example.game.leaderboard.LeaderboardEntry
import com.example.game.money.PlayerMatchStatistics

enum class MatchPhaseStatus {
    ACTIVE,
    PAUSED,
    GAME_OVER,
}

/**
 * Manages single-match lifecycle state (active gameplay, pause, Game Over, survival timer,
 * elimination tally, and final ranking snapshot).
 */
class MatchManager(
    initialWeight: Long = GameConstants.INITIAL_WORM_WEIGHT,
) {
    var status: MatchPhaseStatus = MatchPhaseStatus.ACTIVE
        private set

    var timeSurvivedSeconds: Float = 0f
        private set

    var npcsEliminated: Int = 0
        private set

    var finalRank: Int = 1
        private set

    private var baseWeight: Long = initialWeight

    fun reset(initialWeight: Long = baseWeight) {
        baseWeight = initialWeight
        status = MatchPhaseStatus.ACTIVE
        timeSurvivedSeconds = 0f
        npcsEliminated = 0
        finalRank = 1
    }

    fun setPaused(paused: Boolean) {
        if (status == MatchPhaseStatus.GAME_OVER) return
        status = if (paused) MatchPhaseStatus.PAUSED else MatchPhaseStatus.ACTIVE
    }

    fun advanceTime(dtSeconds: Float) {
        if (status == MatchPhaseStatus.ACTIVE && dtSeconds > 0f) {
            timeSurvivedSeconds += dtSeconds
        }
    }

    fun recordPlayerKills(count: Int) {
        if (count > 0) {
            npcsEliminated += count
        }
    }

    fun endMatchOnPlayerElimination(computedRank: Int) {
        finalRank = computedRank.coerceAtLeast(1)
        status = MatchPhaseStatus.GAME_OVER
    }

    fun buildStatistics(
        playerStats: PlayerMatchStatistics,
        playerWorm: WormEntity,
        totalContenders: Int,
        aliveRank: Int,
        leaderboard: List<LeaderboardEntry>,
        targetZoom: Float,
        minBoostWeight: Long,
    ): MatchStatistics {
        val isOver = status == MatchPhaseStatus.GAME_OVER
        return MatchStatistics(
            totalCashCollected = playerStats.totalCashCollected,
            totalGrowthValue = playerStats.totalGrowthValue,
            currentWeight = playerWorm.weight,
            collectedObjectCount = playerStats.collectedObjectCount,
            goldCoinsCollected = playerStats.goldCoinsCollected,
            highestWeightReached = maxOf(playerStats.highestWeightReached, playerWorm.weight),
            timeSurvivedSeconds = timeSurvivedSeconds,
            npcsEliminated = npcsEliminated,
            currentRank = if (isOver) finalRank else aliveRank,
            totalContenders = totalContenders.coerceAtLeast(1),
            isBoostActive = playerWorm.isBoosting,
            canBoost = playerWorm.isAlive && playerWorm.weight > minBoostWeight,
            isMatchOver = isOver,
            targetZoom = targetZoom,
            leaderboard = leaderboard,
        )
    }
}
