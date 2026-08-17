package org.sergiomc.chess.presentation.ui.components.dialogs

import androidx.activity.ComponentActivity
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.sergiomc.chess.AppLanguage

@RunWith(AndroidJUnit4::class)
class HelpDialogTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun helpDialog_shows_correct_content() {
        val uiLanguage = AppLanguage.English
        val title = HelpContent.chessOnlineTitle(uiLanguage)
        val sections = HelpContent.chessOnlineSections(uiLanguage)

        composeTestRule.setContent {
            Surface {
                HelpDialog(
                    title = title,
                    sections = sections,
                    onDismiss = {}
                )
            }
        }

        // Verify title
        composeTestRule.onNodeWithText(title).assertIsDisplayed()

        // Verify content of the first section
        composeTestRule.onNodeWithText(sections.first().title).assertIsDisplayed()
        composeTestRule.onNodeWithText(sections.first().body).assertIsDisplayed()
    }
}