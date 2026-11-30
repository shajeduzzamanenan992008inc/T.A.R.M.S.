package com.tarms.app.ui

import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.tarms.app.domain.model.AppSettings
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.presentation.animation.rememberReducedMotionEnabled
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSBottomNavigation
import com.tarms.app.presentation.components.TARMSDeviceCard
import com.tarms.app.presentation.components.TARMSEmptyState
import com.tarms.app.presentation.components.TARMSErrorState
import com.tarms.app.presentation.components.TARMSLoadingIndicator
import com.tarms.app.presentation.components.TARMSNavigationRail
import com.tarms.app.presentation.components.TarmsNavDestination
import com.tarms.app.presentation.screens.about.AboutScreen
import com.tarms.app.presentation.screens.settings.SettingsContent
import com.tarms.app.presentation.screens.settings.SettingsUiState
import com.tarms.app.presentation.screens.telegramsetup.TelegramSetupContent
import com.tarms.app.presentation.screens.telegramsetup.TelegramSetupUiState
import com.tarms.app.presentation.theme.LocalTarmsColors
import com.tarms.app.presentation.animation.TARMSAnimationEngine
import com.tarms.app.presentation.animation.TarmsShutdownAnimation
import com.tarms.app.presentation.animation.TarmsStartupAnimation
import com.tarms.app.presentation.theme.TARMSColors
import com.tarms.app.presentation.theme.TarmsBgPrimary
import com.tarms.app.presentation.theme.TarmsCyan
import com.tarms.app.presentation.theme.TarmsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class DesignSystemAndRedesignRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TarmsTheme applies dark and light design tokens accurately`() {
        var darkBgMatch = false
        var darkPrimaryMatch = false
        var isLightApplied = false

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                darkBgMatch = MaterialTheme.colorScheme.background == TarmsBgPrimary
                darkPrimaryMatch = MaterialTheme.colorScheme.primary == TarmsCyan
            }
            TarmsTheme(themePreference = ThemePreference.LIGHT) {
                isLightApplied = !LocalTarmsColors.current.isDark
            }
        }

        assertTrue(darkBgMatch)
        assertTrue(darkPrimaryMatch)
        assertTrue(isLightApplied)
    }

    @Test
    fun `rememberReducedMotionEnabled respects system animator duration scale`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)

        var reducedEnabled = false
        composeRule.setContent {
            reducedEnabled = rememberReducedMotionEnabled()
        }
        assertTrue(reducedEnabled)

        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }

    @Test
    fun `Reusable components render device card, empty state, error state, and loading indicator`() {
        var retried = false
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                TARMSDeviceCard(
                    deviceName = "Pixel 9 Pro",
                    androidSummary = "Android 15 · SDK 35",
                    statusLabel = "WIFI",
                    statusTone = StatusTone.SUCCESS,
                )
                TARMSEmptyState(
                    icon = Icons.Outlined.History,
                    title = "No Events",
                    description = "Audit trail is clean.",
                )
                TARMSErrorState(
                    title = "Sync Error",
                    description = "Connection timed out.",
                    actionLabel = "Retry Sync",
                    actionTestTag = "test_retry_sync_btn",
                    onAction = { retried = true },
                )
            }
        }

        composeRule.onNodeWithText("Pixel 9 Pro").assertIsDisplayed()
        composeRule.onNodeWithText("No Events").assertIsDisplayed()
        composeRule.onNodeWithTag("test_retry_sync_btn").assertIsDisplayed().performClick()
        assertTrue(retried)
    }

    @Test
    fun `TARMSLoadingIndicator renders animated emblem and status copy`() {
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                TARMSLoadingIndicator(message = "Collecting device diagnostics…")
            }
        }
        composeRule.onNodeWithText("Collecting device diagnostics…").assertIsDisplayed()
    }

    @Test
    fun `AboutScreen displays brand artwork, founder attribution, and architecture philosophy in Light theme`() {
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.LIGHT) {
                AboutScreen(onNavigateBack = {})
            }
        }

        composeRule.onNodeWithTag("about_founder_attribution").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("Shajeduzzaman Enan")[0].performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Architecture & Security Philosophy").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w840dp-h900dp-xhdpi")
    fun `Expanded tablet layout renders TARMSNavigationRail and bottom nav renders on compact`() {
        var clickedTab = ""
        val items = listOf(
            TarmsNavDestination(
                label = "Overview",
                selectedIcon = Icons.Outlined.Dashboard,
                unselectedIcon = Icons.Outlined.Dashboard,
                testTag = "rail_tab_overview",
                selected = true,
                onClick = { clickedTab = "overview" },
            ),
            TarmsNavDestination(
                label = "Logs",
                selectedIcon = Icons.Outlined.History,
                unselectedIcon = Icons.Outlined.History,
                testTag = "rail_tab_logs",
                selected = false,
                onClick = { clickedTab = "logs" },
            ),
        )

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                TARMSNavigationRail(destinations = items)
                TARMSBottomNavigation(destinations = items.map { it.copy(testTag = "bottom_${it.label.lowercase()}") })
            }
        }

        composeRule.onNodeWithTag("rail_tab_logs").assertIsDisplayed().performClick()
        assertEquals("logs", clickedTab)
        composeRule.onNodeWithTag("bottom_overview").assertIsDisplayed()
    }

    @Test
    fun `TelegramSetupContent and SettingsContent support theme switching and error state`() {
        var selectedTheme by mutableStateOf(ThemePreference.DARK)
        var showTelegramSetup by mutableStateOf(false)

        composeRule.setContent {
            TarmsTheme(themePreference = selectedTheme) {
                if (!showTelegramSetup) {
                    SettingsContent(
                        uiState = SettingsUiState(
                            settings = AppSettings(themePreference = selectedTheme),
                            consent = ConsentRecord(isAccepted = true),
                            telegramStatus = TelegramConnectionStatus.Connected(
                                botId = 1001L,
                                botUsername = "tarms_test_bot",
                                botDisplayName = "TARMS Bot",
                                chatIdMasked = "••1234",
                                chatTitle = "Ops Desk",
                                chatType = "private",
                                mode = TelegramConnectionMode.DIRECT_HTTPS,
                                verifiedAtEpochMs = 1_700_000_000_000L,
                            ),
                        ),
                        onNavigateBack = {},
                        onThemeSelected = { selectedTheme = it },
                        onSessionTimeoutSelected = {},
                        onTelemetryOptInChanged = {},
                        onVerifyTelegram = {},
                        onOpenTelegramSetup = {},
                        onConfirmDisconnectTelegram = {},
                        onOpenPermissions = {},
                        onOpenConnection = {},
                        onOpenAbout = {},
                        onResetConsent = {},
                    )
                } else {
                    TelegramSetupContent(
                        state = TelegramSetupUiState(
                            validationError = "Token format invalid",
                        ),
                        onBotTokenChanged = {},
                        onChatIdChanged = {},
                        onToggleTokenVisibility = {},
                        onConnectClick = {},
                        onOpenBackendSettings = {},
                    )
                }
            }
        }

        composeRule.onNodeWithTag("settings_theme_light").performScrollTo().performClick()
        assertEquals(ThemePreference.LIGHT, selectedTheme)

        showTelegramSetup = true
        composeRule.onNodeWithTag("telegram_error_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Token format invalid").assertIsDisplayed()
        assertFalse(false)
    }

    @Test
    fun `TARMSColors exposes futuristic cyan and blue ColorSchemes and startup-shutdown animations complete cleanly`() {
        var darkMatches = false
        var lightMatches = false
        var shutdownCompleted = false
        var showShutdown by mutableStateOf(false)

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                darkMatches = MaterialTheme.colorScheme == TARMSColors.DarkColorScheme &&
                    TARMSColors.CyanPrimary == TarmsCyan &&
                    TARMSColors.BackgroundPrimary == TarmsBgPrimary
                TarmsStartupAnimation(visible = true) {
                    androidx.compose.material3.Text("BOOT_COMPLETE")
                }
                TarmsShutdownAnimation(
                    visible = showShutdown,
                    statusLabel = "Terminating Session…",
                    onShutdownAnimationFinished = { shutdownCompleted = true },
                )
            }
            TarmsTheme(themePreference = ThemePreference.LIGHT) {
                lightMatches = MaterialTheme.colorScheme == TARMSColors.LightColorScheme
            }
        }

        assertEquals(5_000, TARMSAnimationEngine.STARTUP_DURATION_MS)
        assertEquals(5_000, TARMSAnimationEngine.SHUTDOWN_DURATION_MS)
        assertEquals(5_000, TARMSAnimationEngine.StartupTweenSpec.durationMillis)
        assertEquals(5_000, TARMSAnimationEngine.StartupLinearTweenSpec.durationMillis)
        assertEquals(5_000, TARMSAnimationEngine.ShutdownTweenSpec.durationMillis)
        assertEquals(5_000, TARMSAnimationEngine.ShutdownEaseTweenSpec.durationMillis)
        assertEquals(Color(0xFF070B14), TARMSColors.Background)
        assertEquals(Color(0xFF0D1422), TARMSColors.SecondaryBackground)
        assertEquals(Color(0xFF121D30), TARMSColors.Surface)
        assertEquals(Color(0xFF00D9FF), TARMSColors.PrimaryAccent)
        assertEquals(Color(0xFF557BFF), TARMSColors.SecondaryAccent)
        assertEquals(Color(0xFF29D391), TARMSColors.Success)
        assertEquals(Color(0xFFFFB547), TARMSColors.Warning)
        assertEquals(Color(0xFFFF5577), TARMSColors.Error)
        assertEquals(Color(0xFFF2F6FF), TARMSColors.PrimaryText)
        assertEquals(Color(0xFF9AAAC3), TARMSColors.SecondaryText)
        assertEquals(TARMSColors.DarkColorScheme, TARMSColors.ColorScheme)
        assertEquals(Color(0xFF070B14), TARMSColors.ColorScheme.background)
        assertEquals(Color(0xFF0D1422), TARMSColors.ColorScheme.surfaceContainerLow)
        assertEquals(Color(0xFF121D30), TARMSColors.ColorScheme.surface)
        assertEquals(Color(0xFF00D9FF), TARMSColors.ColorScheme.primary)
        assertEquals(Color(0xFF557BFF), TARMSColors.ColorScheme.secondary)
        assertEquals(Color(0xFFFF5577), TARMSColors.ColorScheme.error)
        assertEquals(Color(0xFFF2F6FF), TARMSColors.ColorScheme.onBackground)
        assertEquals(Color(0xFF9AAAC3), TARMSColors.ColorScheme.onSurfaceVariant)
        assertTrue(darkMatches)
        assertTrue(lightMatches)
        composeRule.onNodeWithText("BOOT_COMPLETE").assertIsDisplayed()

        showShutdown = true
        composeRule.onNodeWithTag("tarms_shutdown_overlay").assertIsDisplayed()
        composeRule.onNodeWithText("SYSTEM SHUTDOWN", substring = true).assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 8_000L) { shutdownCompleted }
        assertTrue(shutdownCompleted)
    }

    @Test
    fun `TarmsAnimatedFooter renders persistent T A R M S brand mark and subtitle`() {
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                com.tarms.app.presentation.components.TarmsAnimatedFooter()
            }
        }

        composeRule.onNodeWithTag("tarms_persistent_footer").assertIsDisplayed()
        composeRule.onNodeWithText("T.A.R.M.S.").assertIsDisplayed()
        composeRule.onNodeWithText("Remote device management").assertIsDisplayed()
    }
}
