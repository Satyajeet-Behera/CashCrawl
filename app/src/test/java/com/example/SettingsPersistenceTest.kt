package com.example

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.data.DataStoreSettingsRepository
import com.example.data.GraphicsQuality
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
