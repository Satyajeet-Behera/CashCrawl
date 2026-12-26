package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private const val SETTINGS_DATASTORE_NAME = "cash_crawl_settings"

val Context.cashCrawlDataStore: DataStore<Preferences> by preferencesDataStore(
    name = SETTINGS_DATASTORE_NAME,
)

interface SettingsRepository {
    val preferencesFlow: Flow<PlayerPreferences>

    suspend fun setMusicEnabled(enabled: Boolean)
    suspend fun setSfxEnabled(enabled: Boolean)
    suspend fun setHapticsEnabled(enabled: Boolean)
    suspend fun setGraphicsQuality(quality: GraphicsQuality)
    suspend fun setSelectedSkinId(skinId: String)
    suspend fun setSelectedArenaThemeId(themeId: String)
    suspend fun unlockSkinWithCoins(skinId: String, cost: Int): Boolean
    suspend fun setControlsTutorialDismissed(dismissed: Boolean)
}

class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override val preferencesFlow: Flow<PlayerPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val storedArena = prefs[Keys.SELECTED_ARENA_THEME_ID]
            val migrated = prefs[Keys.ARENA_DEFAULT_MIGRATED_V5] == true
            val resolvedArena = when {
                storedArena == null -> PlayerPreferences.DEFAULT_ARENA_THEME_ID
                !migrated && storedArena == PlayerPreferences.LEGACY_DEFAULT_ARENA_THEME_ID ->
                    PlayerPreferences.DEFAULT_ARENA_THEME_ID
                else -> storedArena
            }
            PlayerPreferences(
                musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
                sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                graphicsQuality = GraphicsQuality.fromStored(prefs[Keys.GRAPHICS_QUALITY]),
                selectedSkinId = prefs[Keys.SELECTED_SKIN_ID] ?: PlayerPreferences.DEFAULT_SKIN_ID,
                selectedArenaThemeId = resolvedArena,
                unlockedSkinIds = prefs[Keys.UNLOCKED_SKIN_IDS]
                    ?.takeIf { it.isNotEmpty() }
                    ?: PlayerPreferences.DEFAULT_UNLOCKED_SKINS,
                goldCoins = prefs[Keys.GOLD_COINS] ?: PlayerPreferences.DEFAULT_GOLD_COINS,
                playerName = prefs[Keys.PLAYER_NAME] ?: PlayerPreferences.DEFAULT_PLAYER_NAME,
                controlsTutorialDismissed = prefs[Keys.CONTROLS_TUTORIAL_DISMISSED] ?: false,
            )
        }

    override suspend fun setMusicEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    override suspend fun setSfxEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SFX_ENABLED] = enabled }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    override suspend fun setGraphicsQuality(quality: GraphicsQuality) {
        dataStore.edit { it[Keys.GRAPHICS_QUALITY] = quality.name }
    }

    override suspend fun setSelectedSkinId(skinId: String) {
        dataStore.edit { it[Keys.SELECTED_SKIN_ID] = skinId }
    }

    override suspend fun setSelectedArenaThemeId(themeId: String) {
        dataStore.edit {
            it[Keys.SELECTED_ARENA_THEME_ID] = themeId
            it[Keys.ARENA_DEFAULT_MIGRATED_V5] = true
        }
    }

    override suspend fun unlockSkinWithCoins(skinId: String, cost: Int): Boolean {
        var unlocked = false
        dataStore.edit { prefs ->
            val currentCoins = prefs[Keys.GOLD_COINS] ?: PlayerPreferences.DEFAULT_GOLD_COINS
            val currentSet = prefs[Keys.UNLOCKED_SKIN_IDS]
                ?.takeIf { it.isNotEmpty() }
                ?: PlayerPreferences.DEFAULT_UNLOCKED_SKINS
            if (skinId in currentSet) {
                prefs[Keys.SELECTED_SKIN_ID] = skinId
                unlocked = true
            } else if (currentCoins >= cost && cost >= 0) {
                prefs[Keys.GOLD_COINS] = currentCoins - cost
                prefs[Keys.UNLOCKED_SKIN_IDS] = currentSet + skinId
                prefs[Keys.SELECTED_SKIN_ID] = skinId
                unlocked = true
            }
        }
        return unlocked
    }

    override suspend fun setControlsTutorialDismissed(dismissed: Boolean) {
        dataStore.edit { it[Keys.CONTROLS_TUTORIAL_DISMISSED] = dismissed }
    }

    private object Keys {
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val GRAPHICS_QUALITY = stringPreferencesKey("graphics_quality")
        val SELECTED_SKIN_ID = stringPreferencesKey("selected_skin_id")
        val SELECTED_ARENA_THEME_ID = stringPreferencesKey("selected_arena_theme_id")
        val UNLOCKED_SKIN_IDS = stringSetPreferencesKey("unlocked_skin_ids")
        val GOLD_COINS = intPreferencesKey("gold_coins")
        val PLAYER_NAME = stringPreferencesKey("player_name")
        val CONTROLS_TUTORIAL_DISMISSED = booleanPreferencesKey("controls_tutorial_dismissed")
        val ARENA_DEFAULT_MIGRATED_V5 = booleanPreferencesKey("arena_default_migrated_v5")
    }
}
