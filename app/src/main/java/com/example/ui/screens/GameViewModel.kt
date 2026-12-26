package com.example.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.customization.ArenaThemeDefinition
import com.example.customization.ArenaThemeManager
import com.example.customization.SkinDefinition
import com.example.customization.SkinManager
import com.example.data.GraphicsQuality
import com.example.data.SettingsRepository
import com.example.game.core.GameConfig
import com.example.game.match.MatchStatistics
import com.example.game.rendering.Camera2D
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GameUiState(
    val isPaused: Boolean = false,
    val developerGrowthFactor: Float = 0f,
    val config: GameConfig = GameConfig(),
    val arenaTheme: ArenaThemeDefinition,
    val playerSkin: SkinDefinition,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val sfxEnabled: Boolean = true,
    val controlsTutorialDismissed: Boolean = false,
    val matchStats: MatchStatistics = MatchStatistics(),
) {
    val simulatedZoomPreview: Float
        get() = Camera2D.computeZoomForGrowthFactor(developerGrowthFactor)
}

class GameViewModel(
    private val settingsRepository: SettingsRepository,
    private val skinManager: SkinManager,
    arenaThemeManager: ArenaThemeManager,
) : ViewModel() {

    private val isPausedFlow = MutableStateFlow(false)
    private val developerGrowthFlow = MutableStateFlow(0f)
    private val matchStatsFlow = MutableStateFlow(MatchStatistics())
    private val localTutorialDismissedFlow = MutableStateFlow(false)

    val uiState: StateFlow<GameUiState> = combine(
        settingsRepository.preferencesFlow,
        isPausedFlow,
        developerGrowthFlow,
        matchStatsFlow,
        localTutorialDismissedFlow,
    ) { prefs, paused, devGrowth, stats, localDismissed ->
        val theme = arenaThemeManager.getThemeById(prefs.selectedArenaThemeId)
        val skin = skinManager.getSkinById(prefs.selectedSkinId)
        GameUiState(
            isPaused = paused,
            developerGrowthFactor = devGrowth,
            config = GameConfig(
                graphicsQuality = prefs.graphicsQuality,
                selectedSkinId = skin.id,
                selectedArenaThemeId = theme.id,
            ),
            arenaTheme = theme,
            playerSkin = skin,
            graphicsQuality = prefs.graphicsQuality,
            sfxEnabled = prefs.sfxEnabled,
            controlsTutorialDismissed = prefs.controlsTutorialDismissed || localDismissed,
            matchStats = stats,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GameUiState(
            arenaTheme = arenaThemeManager.themes.first(),
            playerSkin = skinManager.previewSkins.first(),
        ),
    )

    fun resolveSkin(skinId: String): SkinDefinition =
        skinManager.getSkinById(skinId)

    fun setPaused(paused: Boolean) {
        isPausedFlow.value = paused
    }

    fun setDeveloperGrowthFactor(factor: Float) {
        developerGrowthFlow.value = factor.coerceIn(0f, 1f)
    }

    fun onMatchStatisticsUpdated(stats: MatchStatistics) {
        matchStatsFlow.value = stats
    }

    fun resetMatchStats() {
        matchStatsFlow.value = MatchStatistics()
    }

    fun dismissControlsTutorial() {
        localTutorialDismissedFlow.value = true
        viewModelScope.launch {
            settingsRepository.setControlsTutorialDismissed(true)
        }
    }

    class Factory(
        private val settingsRepository: SettingsRepository,
        private val skinManager: SkinManager,
        private val arenaThemeManager: ArenaThemeManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            GameViewModel(settingsRepository, skinManager, arenaThemeManager) as T
    }
}
