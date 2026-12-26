package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w640dp-h360dp-xxhdpi")
class CashCrawlUiAndNavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `horizontal landscape gameplay, wardrobe arena themes, pause restart, and settings flow work`() {
        composeRule.waitForIdle()

        // Home screen required elements
        composeRule.onNodeWithTag("coin_balance_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("player_avatar_badge").assertIsDisplayed()
        composeRule.onNodeWithText("CASH").assertIsDisplayed()
        composeRule.onNodeWithText("CRAWL").assertIsDisplayed()
        composeRule.onNodeWithTag("play_button").assertIsDisplayed()
        composeRule.onNodeWithTag("wardrobe_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_button").assertIsDisplayed()

        // Navigate to Wardrobe -> switch to Arena Backgrounds -> select Emerald Green -> go back
        composeRule.onNodeWithTag("wardrobe_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wardrobe_skin_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("wardrobe_tab_arenas").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wardrobe_arena_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("arena_preview_card").assertIsDisplayed()
        composeRule.onNodeWithTag("arena_card_sky_blue").assertIsDisplayed()
        composeRule.onNodeWithTag("arena_card_emerald_green").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wardrobe_back_button").performClick()
        composeRule.waitForIdle()

        // Enter Game Screen -> verify full-screen SurfaceView, NO joystick/boost button, live HUD, leaderboard, and tutorial
        composeRule.onNodeWithTag("play_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("game_surface_view").assertIsDisplayed()
        composeRule.onNodeWithTag("virtual_joystick").assertDoesNotExist()
        composeRule.onNodeWithTag("boost_reserved_slot").assertDoesNotExist()
        composeRule.onNodeWithTag("hud_weight_card").assertIsDisplayed()
        composeRule.onNodeWithTag("hud_weight_value").assertIsDisplayed()
        composeRule.onNodeWithTag("hud_cash_value").assertIsDisplayed()
        composeRule.onNodeWithTag("leaderboard_card").assertIsDisplayed()
        composeRule.onNodeWithTag("leaderboard_player_row").assertIsDisplayed()
        composeRule.onNodeWithTag("controls_tutorial_banner").assertIsDisplayed()

        // Dismiss first-time tutorial banner permanently
        composeRule.onNodeWithTag("dismiss_tutorial_button").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("controls_tutorial_banner").assertDoesNotExist()

        // Pause -> verify Resume, Restart, Return to Home -> test Restart & Return to Home
        composeRule.onNodeWithTag("pause_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pause_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("resume_button").assertIsDisplayed()
        composeRule.onNodeWithTag("restart_button").assertIsDisplayed()
        composeRule.onNodeWithTag("exit_home_button").assertIsDisplayed()

        composeRule.onNodeWithTag("restart_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("game_surface_view").assertIsDisplayed()
        composeRule.onNodeWithTag("virtual_joystick").assertDoesNotExist()
        composeRule.onNodeWithTag("controls_tutorial_banner").assertDoesNotExist()

        composeRule.onNodeWithTag("pause_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("exit_home_button").performClick()
        composeRule.waitForIdle()

        // Navigate to Settings Screen -> verify persistence controls -> return Home
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("music_switch").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sfx_switch").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("haptics_switch").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("quality_high_chip").performScrollTo().performClick()
        composeRule.onNodeWithTag("privacy_policy_item").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_return_home_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("play_button").assertIsDisplayed()
    }
}
