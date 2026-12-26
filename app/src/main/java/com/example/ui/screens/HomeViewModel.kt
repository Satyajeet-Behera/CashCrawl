package com.example.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.customization.SkinDefinition
import com.example.customization.SkinManager
import com.example.data.PlayerPreferences
import com.example.data.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val playerName: String = PlayerPreferences.DEFAULT_PLAYER_NAME,
    val goldCoins: Int = PlayerPreferences.DEFAULT_GOLD_COINS,
    val equippedSkin: SkinDefinition,
)

class HomeViewModel(
    settingsRepository: SettingsRepository,
    skinManager: SkinManager,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = settingsRepository.preferencesFlow
        .map { prefs ->
            HomeUiState(
                playerName = prefs.playerName,
                goldCoins = prefs.goldCoins,
                equippedSkin = skinManager.getSkinById(prefs.selectedSkinId),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState(
                equippedSkin = skinManager.previewSkins.first(),
            ),
        )

    class Factory(
        private val settingsRepository: SettingsRepository,
        private val skinManager: SkinManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HomeViewModel(settingsRepository, skinManager) as T
    }
}
