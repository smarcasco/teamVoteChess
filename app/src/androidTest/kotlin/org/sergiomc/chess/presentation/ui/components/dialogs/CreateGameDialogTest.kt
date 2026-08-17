package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.sergiomc.chess.AppLanguage
import org.sergiomc.chess.MainActivity
import org.sergiomc.chess.UiText
import org.sergiomc.chess.domain.model.Team

@RunWith(AndroidJUnit4::class)
class CreateGameDialogTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun freePlay_hides_online_fields_and_shows_play_button() {
        val uiLanguage = AppLanguage.Spanish
        composeTestRule.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                CreateGameDialog(
                    uiLanguage = uiLanguage,
                    userCoins = 100,
                    myTeams = listOf(Team("team1", "Equipo 1")),
                    onDismiss = {},
                    onConfirm = { _, _, _, _, _, _, _, _, _, _ -> },
                    onFreePlay = {}
                )
            }
        }

        // Select the "Juego libre" option
        composeTestRule.onNodeWithText("Juego libre").performClick()

        // The online-only fields should not be present
        Assert.assertTrue(
            composeTestRule.onAllNodesWithText(UiText.gameNameLabel(uiLanguage))
                .fetchSemanticsNodes().isEmpty()
        )
        Assert.assertTrue(
            composeTestRule.onAllNodesWithText("Visibilidad").fetchSemanticsNodes().isEmpty()
        )
        Assert.assertTrue(
            composeTestRule.onAllNodesWithText(UiText.voteDuration(uiLanguage))
                .fetchSemanticsNodes().isEmpty()
        )
        Assert.assertTrue(
            composeTestRule.onAllNodesWithText(UiText.selectTeam(uiLanguage)).fetchSemanticsNodes()
                .isEmpty()
        )

        // Play button should be visible (label uses Spanish/English literal in the dialog)
        composeTestRule.onNodeWithText(if (uiLanguage == AppLanguage.Spanish) "Jugar" else "Play").assertIsDisplayed()
    }

    @Test
    fun selecting_other_mode_shows_online_fields_again() {
        val uiLanguage = AppLanguage.Spanish
        composeTestRule.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                CreateGameDialog(
                    uiLanguage = uiLanguage,
                    userCoins = 100,
                    myTeams = listOf(Team("team1", "Equipo 1")),
                    onDismiss = {},
                    onConfirm = { _, _, _, _, _, _, _, _, _, _ -> },
                    onFreePlay = {}
                )
            }
        }

        // Select free then select another mode to ensure fields reappear
        composeTestRule.onNodeWithText("Juego libre").performClick()
        // now select the first human mode (its label comes from UiText)
        composeTestRule.onNodeWithText(UiText.modeVsHumansRandom(uiLanguage)).performClick()

        // The online-only fields should now be visible
        composeTestRule.onNodeWithText(UiText.gameNameLabel(uiLanguage)).assertIsDisplayed()
        composeTestRule.onNodeWithText("Visibilidad").assertIsDisplayed()
        composeTestRule.onNodeWithText(UiText.voteDuration(uiLanguage)).assertIsDisplayed()
        composeTestRule.onNodeWithText(UiText.selectTeam(uiLanguage)).assertIsDisplayed()
    }
}