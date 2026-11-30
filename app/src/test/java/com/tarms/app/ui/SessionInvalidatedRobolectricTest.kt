package com.tarms.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.presentation.screens.auth.SessionInvalidatedScreen
import com.tarms.app.presentation.theme.TarmsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class SessionInvalidatedRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `gate renders the sanitized reason and offers re-authentication`() {
        var reauthClicks = 0
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                SessionInvalidatedScreen(
                    reason = "Session revoked by device owner.",
                    onReauthenticate = { reauthClicks += 1 },
                )
            }
        }

        composeRule.onNodeWithTag("auth_invalidated_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Session Ended").assertIsDisplayed()
        composeRule.onNodeWithText("Session revoked by device owner.").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_invalidated_reauth_button").assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertEquals(1, reauthClicks) }
    }

    @Test
    fun `gate never renders command or preference data`() {
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.LIGHT) {
                SessionInvalidatedScreen(
                    reason = "Session expired on the authoritative server clock.",
                    onReauthenticate = {},
                )
            }
        }

        // Sensitive row markers used by the history/preference screens must be absent.
        assertTrue(composeRule.onAllNodesWithText("Summary", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Battery", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("REFRESH_TELEMETRY", substring = true).fetchSemanticsNodes().isEmpty())
    }
}
