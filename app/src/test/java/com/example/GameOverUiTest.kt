package com.example

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.customization.ArenaThemeManager
import com.example.customization.SkinManager
import com.example.data.DataStoreSettingsRepository
import com.example.game.leaderboard.LeaderboardEntry
import com.example.game.match.MatchPhaseStatus
import com.example.game.match.MatchStatistics
import com.example.ui.screens.GameScreen
import com.example.ui.screens.GameViewModel
import com.example.ui.theme.CashCrawlTheme
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w640dp-h360dp-xxhdpi")
class GameOverUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `game over dialog displays full match summary and supports restart and exit home`() {
        val scope = CoroutineScope(Job() + Dispatchers.IO)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(tempFolder.newFolder(), "gameover_ui.preferences_pb") },
        )
        val repo = DataStoreSettingsRepository(dataStore)
        val viewModel = GameViewModel(
            settingsRepository = repo,
            skinManager = SkinManager(repo),
            arenaThemeManager = ArenaThemeManager(repo),
        )
        var exitedHome = false

        composeRule.setContent {
            CashCrawlTheme {
                GameScreen(
                    viewModel = viewModel,
                    onExitToHome = { exitedHome = true },
                )
            }
        }
        composeRule.waitForIdle()

        // Publish a completed match summary -> Game Over dialog appears with all required stats
        viewModel.onMatchStatisticsUpdated(
            MatchStatistics(
                totalCashCollected = 420L,
                currentWeight = 520L,
                highestWeightReached = 545L,
                collectedObjectCount = 24,
                goldCoinsCollected = 15,
                npcsEliminated = 3,
                timeSurvivedSeconds = 75f,
                currentRank = 2,
                totalContenders = 7,
                isBoostActive = false,
                canBoost = false,
                isMatchOver = true,
                leaderboard = listOf(
                    LeaderboardEntry(1, 104L, "Bullion Bot", 610L, false),
                    LeaderboardEntry(2, 1L, "Player", 520L, true),
                ),
            ),
        )
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("game_over_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("gameover_weight")
            .assertIsDisplayed()
            .assert(androidx.compose.ui.test.hasAnyDescendant(androidx.compose.ui.test.hasText("520")))
        composeRule.onNodeWithTag("gameover_cash")
            .assertIsDisplayed()
            .assert(androidx.compose.ui.test.hasAnyDescendant(androidx.compose.ui.test.hasText("$420")))
        composeRule.onNodeWithTag("gameover_pickups")
            .assertIsDisplayed()
            .assert(androidx.compose.ui.test.hasAnyDescendant(androidx.compose.ui.test.hasText("24")))
        composeRule.onNodeWithTag("gameover_time")
            .assertIsDisplayed()
            .assert(androidx.compose.ui.test.hasAnyDescendant(androidx.compose.ui.test.hasText("1:15")))
        composeRule.onNodeWithTag("gameover_eliminations")
            .assertIsDisplayed()
            .assert(androidx.compose.ui.test.hasAnyDescendant(androidx.compose.ui.test.hasText("3")))
        composeRule.onNodeWithTag("gameover_rank")
            .assertIsDisplayed()
            .assert(androidx.compose.ui.test.hasAnyDescendant(androidx.compose.ui.test.hasText("#2/7")))

        // Clicking Restart dismisses Game Over and resets match stats
        composeRule.onNodeWithTag("gameover_restart_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("game_over_screen").assertDoesNotExist()

        // Trigger Game Over again and verify Return to Home callback
        viewModel.onMatchStatisticsUpdated(
            MatchStatistics(
                totalCashCollected = 90L,
                currentWeight = 190L,
                isMatchOver = true,
            ),
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gameover_home_button").performClick()
        composeRule.waitForIdle()
        assertTrue(exitedHome)

        scope.cancel()
    }
}
