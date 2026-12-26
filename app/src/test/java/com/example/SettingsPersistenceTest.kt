package com.example

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.data.DataStoreSettingsRepository
import com.example.data.GraphicsQuality
import com.example.data.PlayerPreferences
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsPersistenceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `fresh installation defaults to sky_blue arena theme`() = runTest {
        val storeFile = File(tempFolder.newFolder(), "fresh_install.preferences_pb")
        val scope = CoroutineScope(Job() + Dispatchers.IO)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { storeFile },
        )
        val repo = DataStoreSettingsRepository(dataStore)
        val prefs = repo.preferencesFlow.first()

        assertEquals(PlayerPreferences.DEFAULT_ARENA_THEME_ID, "sky_blue")
        assertEquals("sky_blue", prefs.selectedArenaThemeId)
        scope.cancel()
    }

    @Test
    fun `legacy deep_ocean_blue default migrates to sky_blue while manual theme choice is preserved`() = runTest {
        val legacyStoreFile = File(tempFolder.newFolder(), "legacy_default.preferences_pb")
        val scope1 = CoroutineScope(Job() + Dispatchers.IO)
        val dsLegacy = PreferenceDataStoreFactory.create(scope = scope1, produceFile = { legacyStoreFile })
        val themeKey = stringPreferencesKey("selected_arena_theme_id")
        dsLegacy.edit { prefs ->
            prefs[themeKey] = PlayerPreferences.LEGACY_DEFAULT_ARENA_THEME_ID
        }
        val repoLegacy = DataStoreSettingsRepository(dsLegacy)
        val migratedPrefs = repoLegacy.preferencesFlow.first()
        assertEquals("sky_blue", migratedPrefs.selectedArenaThemeId)
        scope1.cancel()

        // Existing user who intentionally chose Emerald Green must keep Emerald Green after migration
        val manualStoreFile = File(tempFolder.newFolder(), "manual_choice.preferences_pb")
        val scope2 = CoroutineScope(Job() + Dispatchers.IO)
        val dsManual = PreferenceDataStoreFactory.create(scope = scope2, produceFile = { manualStoreFile })
        dsManual.edit { prefs ->
            prefs[themeKey] = "emerald_green"
        }
        val repoManual = DataStoreSettingsRepository(dsManual)
        val preservedPrefs = repoManual.preferencesFlow.first()
        assertEquals("emerald_green", preservedPrefs.selectedArenaThemeId)
        scope2.cancel()
    }

    @Test
    fun `settings and skin changes persist across repository instances`() = runTest {
        val storeFile = File(tempFolder.newFolder(), "cash_crawl_test.preferences_pb")

        // Session 1: write user settings & unlock coin skin
        val scope1 = CoroutineScope(Job() + Dispatchers.IO)
        val dataStore1 = PreferenceDataStoreFactory.create(
            scope = scope1,
            produceFile = { storeFile },
        )
        val repo1 = DataStoreSettingsRepository(dataStore1)
        repo1.setMusicEnabled(false)
        repo1.setSfxEnabled(false)
        repo1.setHapticsEnabled(true)
        repo1.setGraphicsQuality(GraphicsQuality.HIGH)
        repo1.setSelectedArenaThemeId("royal_purple")
        repo1.setControlsTutorialDismissed(true)
        val unlocked = repo1.unlockSkinWithCoins("bullion_buddy", cost = 150)
        assertTrue(unlocked)

        val savedInSession1 = repo1.preferencesFlow.first()
        assertFalse(savedInSession1.musicEnabled)
        assertFalse(savedInSession1.sfxEnabled)
        assertEquals(GraphicsQuality.HIGH, savedInSession1.graphicsQuality)
        assertEquals("bullion_buddy", savedInSession1.selectedSkinId)
        assertEquals("royal_purple", savedInSession1.selectedArenaThemeId)
        assertTrue(savedInSession1.controlsTutorialDismissed)
        assertEquals(100, savedInSession1.goldCoins)
        scope1.cancel()

        // Session 2: new DataStore & repository reading the same persisted file
        val scope2 = CoroutineScope(Job() + Dispatchers.IO)
        val dataStore2 = PreferenceDataStoreFactory.create(
            scope = scope2,
            produceFile = { storeFile },
        )
        val repo2 = DataStoreSettingsRepository(dataStore2)
        val reloaded = repo2.preferencesFlow.first()
        assertFalse(reloaded.musicEnabled)
        assertFalse(reloaded.sfxEnabled)
        assertTrue(reloaded.hapticsEnabled)
        assertEquals(GraphicsQuality.HIGH, reloaded.graphicsQuality)
        assertEquals("bullion_buddy", reloaded.selectedSkinId)
        assertEquals("royal_purple", reloaded.selectedArenaThemeId)
        assertTrue(reloaded.controlsTutorialDismissed)
        assertTrue("bullion_buddy" in reloaded.unlockedSkinIds)
        assertEquals(100, reloaded.goldCoins)
        scope2.cancel()
    }

    @Test
    fun `unlockSkinWithCoins fails gracefully when balance is insufficient`() = runTest {
        val storeFile = File(tempFolder.newFolder(), "cash_crawl_coins.preferences_pb")
        val scope = CoroutineScope(Job() + Dispatchers.IO)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { storeFile },
        )
        val repo = DataStoreSettingsRepository(dataStore)

        val unlocked = repo.unlockSkinWithCoins("mint_banknote", cost = 350)
        assertFalse(unlocked)

        val prefs = repo.preferencesFlow.first()
        assertEquals(250, prefs.goldCoins)
        assertFalse("mint_banknote" in prefs.unlockedSkinIds)
        scope.cancel()
    }
}
