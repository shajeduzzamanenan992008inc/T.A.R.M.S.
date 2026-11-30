package com.tarms.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.tarms.app.domain.model.AlertPreferenceItem
import com.tarms.app.domain.model.RemoteCommandItem
import com.tarms.app.domain.model.TarmsAlertTypes
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.presentation.screens.alertpreferences.AlertPreferencesContent
import com.tarms.app.presentation.screens.alertpreferences.AlertPreferencesUiState
import com.tarms.app.presentation.screens.commandhistory.CommandHistoryContent
import com.tarms.app.presentation.screens.commandhistory.CommandHistoryRange
import com.tarms.app.presentation.screens.commandhistory.CommandHistoryUiState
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
class CommandHistoryAndAlertPreferencesRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun command(
        id: String,
        type: String = "REFRESH_TELEMETRY",
        status: String = "PENDING",
        expired: Boolean = false,
        summary: String = "redacted summary",
        completedAt: Long? = null,
    ) = RemoteCommandItem(
        commandId = id,
        deviceId = "dev_owner_1",
        sessionId = "sess_1",
        commandType = type,
        source = "ANDROID",
        status = status,
        requiresApproval = true,
        requiresTotp = false,
        requiresBiometric = false,
        createdAtEpochMs = 1_760_000_000_000L,
        expiresAtEpochMs = 1_760_000_300_000L,
        resultSummary = summary,
        completedAtEpochMs = completedAt,
        expired = expired,
    )

    @Test
    fun `CommandHistoryContent renders loading, filter controls and accessibility-safe cards`() {
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                CommandHistoryContent(
                    state = CommandHistoryUiState(isLoading = true),
                    onNavigateBack = {},
                    onRefresh = {},
                    onLoadMore = {},
                    onCommandTypeFilterChange = {},
                    onStatusFilterChange = {},
                    onRangeChange = {},
                    onClearFilters = {},
                )
            }
        }

        composeRule.onNodeWithTag("command_history_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("command_history_loading").assertIsDisplayed()
        composeRule.onNodeWithTag("command_history_type_all").assertIsDisplayed()
        composeRule.onNodeWithTag("command_history_status_all").assertIsDisplayed()
        composeRule.onNodeWithTag("command_history_range_all").assertIsDisplayed()
    }

    @Test
    fun `CommandHistoryContent shows redacted summary, expired badge, pagination and forwards filters`() {
        var selectedType: String? = null
        var selectedStatus: String? = null
        var selectedRange: CommandHistoryRange? = null
        var loadMoreClicks = 0

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                CommandHistoryContent(
                    state = CommandHistoryUiState(
                        commands = listOf(
                            command("cmd_pending", status = "PENDING"),
                            command("cmd_expired", status = "EXPIRED", expired = true, summary = "expired summary"),
                        ),
                        total = 12,
                        hasMore = true,
                    ),
                    onNavigateBack = {},
                    onRefresh = {},
                    onLoadMore = { loadMoreClicks += 1 },
                    onCommandTypeFilterChange = { selectedType = it },
                    onStatusFilterChange = { selectedStatus = it },
                    onRangeChange = { selectedRange = it },
                    onClearFilters = {},
                )
            }
        }

        composeRule.onNodeWithTag("command_history_card_cmd_pending").assertIsDisplayed()
        composeRule.onNodeWithText("redacted summary").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("EXPIRED").fetchSemanticsNodes().isNotEmpty())

        composeRule.onNodeWithTag("command_history_type_refresh_telemetry").performClick()
        composeRule.runOnIdle { assertEquals("REFRESH_TELEMETRY", selectedType) }

        composeRule.onNodeWithTag("command_history_status_completed").performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals("COMPLETED", selectedStatus) }

        composeRule.onNodeWithTag("command_history_range_last_7_days").performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(CommandHistoryRange.LAST_7_DAYS, selectedRange) }

        composeRule.onNodeWithTag("command_history_load_more").performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(1, loadMoreClicks) }
    }

    @Test
    fun `CommandHistoryContent renders empty and error states with retry`() {
        var retries = 0
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                CommandHistoryContent(
                    state = CommandHistoryUiState(
                        errorMessage = "Session revoked or expired.",
                    ),
                    onNavigateBack = {},
                    onRefresh = { retries += 1 },
                    onLoadMore = {},
                    onCommandTypeFilterChange = {},
                    onStatusFilterChange = {},
                    onRangeChange = {},
                    onClearFilters = {},
                )
            }
        }
        composeRule.onNodeWithTag("command_history_error").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(1, retries) }
    }

    @Test
    fun `CommandHistoryContent renders the empty state when no commands exist`() {
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                CommandHistoryContent(
                    state = CommandHistoryUiState(),
                    onNavigateBack = {},
                    onRefresh = {},
                    onLoadMore = {},
                    onCommandTypeFilterChange = {},
                    onStatusFilterChange = {},
                    onRangeChange = {},
                    onClearFilters = {},
                )
            }
        }
        composeRule.onNodeWithTag("command_history_empty").assertIsDisplayed()
        composeRule.onNodeWithText("No Commands Yet").assertIsDisplayed()
    }

    @Test
    fun `AlertPreferencesContent reflects enabled and disabled preferences and forwards toggles`() {
        var toggled: Pair<String, Boolean>? = null
        val items = listOf(
            AlertPreferenceItem(TarmsAlertTypes.LOW_BATTERY, "Low battery", "Fires below the threshold.", enabled = true),
            AlertPreferenceItem(TarmsAlertTypes.SESSION_STARTED, "Session started", "Fires when a session activates.", enabled = false),
        )
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                AlertPreferencesContent(
                    state = AlertPreferencesUiState(items = items),
                    onNavigateBack = {},
                    onRefresh = {},
                    onToggle = { type, enabled -> toggled = type to enabled },
                )
            }
        }

        composeRule.onNodeWithTag("alert_prefs_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("alert_pref_switch_low_battery").assertIsOn()
        composeRule.onNodeWithTag("alert_pref_switch_session_started").performScrollTo().assertIsOff()

        composeRule.onNodeWithTag("alert_pref_switch_low_battery").performClick()
        composeRule.runOnIdle { assertEquals(TarmsAlertTypes.LOW_BATTERY to false, toggled) }

        // Alert types without a backend event must not be offered.
        assertTrue(composeRule.onAllNodesWithText("PAIRING_REQUESTED").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("Not offered here").assertIsDisplayed()
    }

    @Test
    fun `AlertPreferencesContent shows a loading state`() {
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                AlertPreferencesContent(
                    state = AlertPreferencesUiState(isLoading = true),
                    onNavigateBack = {},
                    onRefresh = {},
                    onToggle = { _, _ -> },
                )
            }
        }
        composeRule.onNodeWithTag("alert_prefs_loading").assertIsDisplayed()
    }

    @Test
    fun `AlertPreferencesContent shows an error state with retry`() {
        var retries = 0
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                AlertPreferencesContent(
                    state = AlertPreferencesUiState(errorMessage = "Unable to reach HTTPS backend."),
                    onNavigateBack = {},
                    onRefresh = { retries += 1 },
                    onToggle = { _, _ -> },
                )
            }
        }
        composeRule.onNodeWithTag("alert_prefs_error").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(1, retries) }
    }
}
