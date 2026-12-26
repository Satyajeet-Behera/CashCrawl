package com.example

import android.content.Context
import com.example.customization.ArenaThemeManager
import com.example.customization.SkinManager
import com.example.data.DataStoreSettingsRepository
import com.example.data.SettingsRepository
import com.example.data.cashCrawlDataStore
import com.example.economy.CurrencyManager

class AppContainer(context: Context) {
    val settingsRepository: SettingsRepository = DataStoreSettingsRepository(
        dataStore = context.applicationContext.cashCrawlDataStore,
    )
    val currencyManager: CurrencyManager = CurrencyManager(settingsRepository)
    val skinManager: SkinManager = SkinManager(settingsRepository)
    val arenaThemeManager: ArenaThemeManager = ArenaThemeManager(settingsRepository)
}
