package com.example.game.core

import com.example.game.money.MatchStatsSnapshot

sealed interface GamePhaseState {
    data class ActiveGameplay(
        val worldWidth: Float = GameConstants.WORLD_WIDTH,
        val worldHeight: Float = GameConstants.WORLD_HEIGHT,
        val cameraZoom: Float = GameConstants.SMALL_WORM_ZOOM,
        val growthFactor: Float = 0f,
        val isPaused: Boolean = false,
        val matchStats: MatchStatsSnapshot = MatchStatsSnapshot(),
    ) : GamePhaseState
}
