package com.example.economy

import com.example.data.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Phase 1 currency facade over persisted player coin balance.
 * Gameplay coin earning, multiplier boosts, and round payouts will integrate here in Phase 3+.
 */
class CurrencyManager(
    private val settingsRepository: SettingsRepository,
) {
    val goldCoinsFlow: Flow<Int> = settingsRepository.preferencesFlow.map { it.goldCoins }
}
