package com.tarms.app.ui

import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.tarms.app.domain.model.ConnectionState
import com.tarms.app.domain.model.ConnectionStatusSnapshot
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.NetworkTransport
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.presentation.MainActivity
import com.tarms.app.presentation.components.TARMSBottomNavigation
import com.tarms.app.presentation.components.TarmsAnimatedFooter
import com.tarms.app.presentation.components.TarmsFooterHeight
import com.tarms.app.presentation.components.TarmsNavDestination
import com.tarms.app.presentation.screens.connection.ConnectionStatusContent
import com.tarms.app.presentation.screens.connection.ConnectionUiState
import com.tarms.app.presentation.screens.pairing.PairingContent
import com.tarms.app.presentation.screens.pairing.PairingUiState
import com.tarms.app.presentation.screens.telegramsetup.TelegramSetupContent
import com.tarms.app.presentation.screens.telegramsetup.TelegramSetupUiState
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
class KeyboardImeLayoutRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun dispatchImeInsets(rootView: android.view.View, imeBottomPx: Int) {
        composeRule.runOnUiThread {
            val builder = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 72, 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, 48))
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, imeBottomPx))
                .setVisible(WindowInsetsCompat.Type.ime(), imeBottomPx > 0)
            ViewCompat.dispatchApplyWindowInsets(rootView, builder.build())
            rootView.requestLayout()
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `MainActivity configures adjustResize softInputMode for IME resize compatibility`() {
        val pm = composeRule.activity.packageManager
        val info = pm.getActivityInfo(
            android.content.ComponentName(composeRule.activity, MainActivity::class.java),
            PackageManager.GET_META_DATA,
        )
        val adjustMode = info.softInputMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST
        assertEquals(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE, adjustMode)
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Test
    fun `TelegramSetupContent handles Bot Token focus, Chat ID switch, long token paste, and repeated IME toggle cleanly`() {
        var uiState by mutableStateOf(TelegramSetupUiState())
        var connectClicks = 0
        var hostView: android.view.View? = null
        var imeVisibleObserved = false

        composeRule.setContent {
            hostView = LocalView.current
            imeVisibleObserved = WindowInsets.isImeVisible
            TarmsTheme(themePreference = ThemePreference.DARK) {
                TelegramSetupContent(
                    state = uiState,
                    onBotTokenChanged = { uiState = uiState.copy(botTokenInput = it, validationError = null) },
                    onChatIdChanged = { uiState = uiState.copy(chatIdInput = it, validationError = null) },
                    onToggleTokenVisibility = { uiState = uiState.copy(isTokenVisible = !uiState.isTokenVisible) },
                    onConnectClick = { connectClicks++ },
                    onDisconnectClick = {},
                )
            }
        }
        composeRule.waitForIdle()
        val rootView = requireNotNull(hostView)

        // Open keyboard (~320dp in xxhdpi ~= 960px) and focus Bot Token field
        dispatchImeInsets(rootView, imeBottomPx = 960)
        composeRule.onNodeWithTag("telegram_bot_token_input").requestFocus()
        composeRule.waitForIdle()
        assertTrue(imeVisibleObserved)

        val longBotToken = "7123456789:AAFakeLongPastedBotToken_ABCDEFGHIJKLMNOPQRSTUVWXYZ_123456"
        composeRule.onNodeWithTag("telegram_bot_token_input").performTextInput(longBotToken)
        composeRule.waitForIdle()

        val tokenBounds = composeRule.onNodeWithTag("telegram_bot_token_input")
            .performScrollTo()
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        assertTrue("Bot token input collapsed unexpectedly", (tokenBounds.bottom - tokenBounds.top) >= 48.dp)

        // Switch focus to Chat ID with IME still open
        composeRule.onNodeWithTag("telegram_chat_id_input").requestFocus()
        composeRule.onNodeWithTag("telegram_chat_id_input").performTextInput("987654321")
        composeRule.waitForIdle()

        val chatBounds = composeRule.onNodeWithTag("telegram_chat_id_input")
            .performScrollTo()
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val tokenBoundsAfterScroll = composeRule.onNodeWithTag("telegram_bot_token_input")
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Expected Chat ID input (top=${chatBounds.top}) below Bot Token input (bottom=${tokenBoundsAfterScroll.bottom})",
            chatBounds.top >= tokenBoundsAfterScroll.bottom,
        )

        // Connect button remains reachable and interactive with keyboard open
        composeRule.onNodeWithTag("telegram_connect_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()
        assertEquals(1, connectClicks)

        // Repeatedly close and reopen keyboard without losing inputs
        dispatchImeInsets(rootView, imeBottomPx = 0)
        assertFalse(imeVisibleObserved)
        dispatchImeInsets(rootView, imeBottomPx = 960)
        assertTrue(imeVisibleObserved)
        dispatchImeInsets(rootView, imeBottomPx = 0)
        assertFalse(imeVisibleObserved)

        assertEquals(longBotToken, uiState.botTokenInput)
        assertEquals("987654321", uiState.chatIdInput)
        composeRule.onNodeWithTag("telegram_status_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("telegram_connect_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w320dp-h568dp-xxhdpi")
    fun `TelegramSetupContent remains usable with simulated IME open on small compact screen`() {
        var uiState by mutableStateOf(TelegramSetupUiState())
        var hostView: android.view.View? = null

        composeRule.setContent {
            hostView = LocalView.current
            TarmsTheme(themePreference = ThemePreference.DARK) {
                TelegramSetupContent(
                    state = uiState,
                    onBotTokenChanged = { uiState = uiState.copy(botTokenInput = it) },
                    onChatIdChanged = { uiState = uiState.copy(chatIdInput = it) },
                    onToggleTokenVisibility = {},
                    onConnectClick = {},
                    onDisconnectClick = {},
                )
            }
        }
        composeRule.waitForIdle()
        dispatchImeInsets(requireNotNull(hostView), imeBottomPx = 780)

        composeRule.onNodeWithTag("telegram_bot_token_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("telegram_chat_id_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("telegram_connect_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w640dp-h360dp-xxhdpi")
    fun `TelegramSetupContent remains scrollable and keeps inputs and action button accessible in landscape with IME open`() {
        var uiState by mutableStateOf(TelegramSetupUiState())
        var connectClicks = 0
        var hostView: android.view.View? = null

        composeRule.setContent {
            hostView = LocalView.current
            TarmsTheme(themePreference = ThemePreference.LIGHT) {
                TelegramSetupContent(
                    state = uiState,
                    onBotTokenChanged = { uiState = uiState.copy(botTokenInput = it) },
                    onChatIdChanged = { uiState = uiState.copy(chatIdInput = it) },
                    onToggleTokenVisibility = {},
                    onConnectClick = { connectClicks++ },
                    onDisconnectClick = {},
                )
            }
        }
        composeRule.waitForIdle()
        dispatchImeInsets(requireNotNull(hostView), imeBottomPx = 420)

        composeRule.onNodeWithTag("telegram_bot_token_input").performScrollTo().requestFocus()
        composeRule.onNodeWithTag("telegram_bot_token_input").performTextInput("7123456789:AAFakeLandscapeToken_1234567890abcdef")
        composeRule.onNodeWithTag("telegram_chat_id_input").performScrollTo().performTextInput("-100123456789")
        composeRule.onNodeWithTag("telegram_connect_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertEquals(1, connectClicks)
        assertEquals("-100123456789", uiState.chatIdInput)
    }

    @Test
    fun `PairingContent and ConnectionStatusContent keep editable inputs and action buttons accessible with IME open`() {
        var pairingState by mutableStateOf(
            PairingUiState(
                consent = ConsentRecord(isAccepted = true, acceptedAtEpochMs = 1_000L),
                backendConfigured = true,
            ),
        )
        var connectionState by mutableStateOf(
            ConnectionUiState(
                snapshot = ConnectionStatusSnapshot(
                    backendBaseUrl = "https://api.tarms.example",
                    networkTransport = NetworkTransport.WIFI,
                    connectionState = ConnectionState.Connected("api.tarms.example", 22L, 1_000L),
                ),
                endpointInput = "https://api.tarms.example",
            ),
        )
        var screenMode by mutableStateOf("PAIRING")
        var hostView: android.view.View? = null
        var verifyClicks = 0
        var saveClicks = 0

        composeRule.setContent {
            hostView = LocalView.current
            TarmsTheme(themePreference = ThemePreference.DARK) {
                if (screenMode == "PAIRING") {
                    PairingContent(
                        state = pairingState,
                        onNavigateBack = {},
                        onOpenConnection = {},
                        onOpenPermissions = {},
                        onRegisterDevice = {},
                        onRefreshAuthorization = {},
                        onGenerateCode = {},
                        onCodeInputChanged = { pairingState = pairingState.copy(codeInput = it) },
                        onOperatorHintChanged = { pairingState = pairingState.copy(operatorHintInput = it) },
                        onVerifyPairing = { verifyClicks++ },
                        onRevokePairing = {},
                        onRequestUnpair = {},
                        onDismissUnpair = {},
                        onConfirmUnpair = {},
                    )
                } else {
                    ConnectionStatusContent(
                        state = connectionState,
                        onNavigateBack = {},
                        onEndpointChanged = { connectionState = connectionState.copy(endpointInput = it) },
                        onSaveEndpoint = { saveClicks++ },
                        onCheckHealth = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        val rootView = requireNotNull(hostView)
        dispatchImeInsets(rootView, imeBottomPx = 900)

        composeRule.onNodeWithTag("pairing_code_input").performScrollTo().performTextInput("ABCD-2345")
        composeRule.onNodeWithTag("pairing_operator_input").performScrollTo().performTextInput("Support Lead")
        composeRule.onNodeWithTag("pairing_verify_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals("ABCD-2345", pairingState.codeInput)
        assertEquals("Support Lead", pairingState.operatorHintInput)
        assertEquals(1, verifyClicks)

        screenMode = "CONNECTION"
        composeRule.waitForIdle()
        dispatchImeInsets(rootView, imeBottomPx = 900)

        composeRule.onNodeWithTag("connection_endpoint_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("connection_save_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("connection_check_health_button").performScrollTo().assertIsDisplayed()
        composeRule.waitForIdle()
        assertEquals(1, saveClicks)
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Test
    fun `Bottom bar visibility gate hides chrome immediately while IME WindowInsets are active`() {
        var hostView: android.view.View? = null
        composeRule.setContent {
            hostView = LocalView.current
            val imeVisible = WindowInsets.isImeVisible
            TarmsTheme(themePreference = ThemePreference.DARK) {
                if (!imeVisible) {
                    Text(
                        text = "Bottom Nav Stub",
                        modifier = Modifier.testTag("ime_sensitive_bottom_bar"),
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ime_sensitive_bottom_bar").assertIsDisplayed()

        dispatchImeInsets(requireNotNull(hostView), imeBottomPx = 900)
        composeRule.onNodeWithTag("ime_sensitive_bottom_bar").assertDoesNotExist()

        dispatchImeInsets(requireNotNull(hostView), imeBottomPx = 0)
        composeRule.onNodeWithTag("ime_sensitive_bottom_bar").assertIsDisplayed()
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Test
    fun `Adaptive footer and bottom nav hide during IME visibility and restore without duplicate inset padding`() {
        var hostView: android.view.View? = null
        var uiState by mutableStateOf(TelegramSetupUiState())
        var contentHeightPx = 0

        composeRule.setContent {
            hostView = LocalView.current
            val imeVisible = WindowInsets.isImeVisible
            TarmsTheme(themePreference = ThemePreference.DARK) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val showFooter = !imeVisible && maxHeight >= 420.dp
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .onSizeChanged { contentHeightPx = it.height }
                                .let { mod ->
                                    if (showFooter) {
                                        mod
                                            .consumeWindowInsets(WindowInsets.navigationBars)
                                            .consumeWindowInsets(PaddingValues(bottom = TarmsFooterHeight))
                                    } else {
                                        mod
                                    }
                                },
                        ) {
                            TelegramSetupContent(
                                state = uiState,
                                onBotTokenChanged = { uiState = uiState.copy(botTokenInput = it) },
                                onChatIdChanged = { uiState = uiState.copy(chatIdInput = it) },
                                onToggleTokenVisibility = {},
                                onConnectClick = {},
                                onDisconnectClick = {},
                            )
                        }
                        if (!imeVisible) {
                            TARMSBottomNavigation(
                                destinations = listOf(
                                    TarmsNavDestination("Overview", Icons.Outlined.Dashboard, Icons.Outlined.Dashboard, "nav_overview_ime_test", true) {},
                                    TarmsNavDestination("Settings", Icons.Outlined.Settings, Icons.Outlined.Settings, "nav_settings_ime_test", false) {},
                                ),
                                windowInsets = if (showFooter) WindowInsets(0, 0, 0, 0) else WindowInsets.navigationBars,
                            )
                        }
                        AnimatedVisibility(visible = showFooter) {
                            TarmsAnimatedFooter()
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        val rootView = requireNotNull(hostView)

        // Dispatch initial system bars without IME
        dispatchImeInsets(rootView, imeBottomPx = 0)
        val heightClosed = contentHeightPx
        composeRule.onNodeWithTag("tarms_persistent_footer").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_overview_ime_test").assertIsDisplayed()

        // Open keyboard: footer & bottom nav hide immediately, expanding usable content height
        dispatchImeInsets(rootView, imeBottomPx = 960)
        val heightWithIme = contentHeightPx
        composeRule.onNodeWithTag("tarms_persistent_footer").assertDoesNotExist()
        composeRule.onNodeWithTag("nav_overview_ime_test").assertDoesNotExist()
        assertTrue(
            "Expected content area to reclaim footer + bottom nav height when IME opens (closed=$heightClosed, open=$heightWithIme)",
            heightWithIme > heightClosed,
        )

        // Ensure Bot Token, Chat ID, and Connect Bot remain accessible with IME open and footer hidden
        composeRule.onNodeWithTag("telegram_bot_token_input").performScrollTo().performTextInput("7123456789:AAFakeAdaptiveFooterToken_12345")
        composeRule.onNodeWithTag("telegram_chat_id_input").performScrollTo().performTextInput("123456789")
        composeRule.onNodeWithTag("telegram_connect_button").performScrollTo().assertIsDisplayed()

        // Close keyboard: footer & bottom nav restore cleanly with exact initial content height (zero leftover space)
        dispatchImeInsets(rootView, imeBottomPx = 0)
        composeRule.onNodeWithTag("tarms_persistent_footer").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_overview_ime_test").assertIsDisplayed()
        assertEquals(heightClosed, contentHeightPx)
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Test
    @Config(sdk = [35], qualifiers = "w640dp-h360dp-xxhdpi")
    fun `Compact landscape height suppresses footer even without IME so input workspace is preserved`() {
        var hostView: android.view.View? = null
        var uiState by mutableStateOf(TelegramSetupUiState())

        composeRule.setContent {
            hostView = LocalView.current
            val imeVisible = WindowInsets.isImeVisible
            TarmsTheme(themePreference = ThemePreference.LIGHT) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val showFooter = !imeVisible && maxHeight >= 420.dp
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            TelegramSetupContent(
                                state = uiState,
                                onBotTokenChanged = { uiState = uiState.copy(botTokenInput = it) },
                                onChatIdChanged = { uiState = uiState.copy(chatIdInput = it) },
                                onToggleTokenVisibility = {},
                                onConnectClick = {},
                                onDisconnectClick = {},
                            )
                        }
                        AnimatedVisibility(visible = showFooter) {
                            TarmsAnimatedFooter()
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        dispatchImeInsets(requireNotNull(hostView), imeBottomPx = 0)
        composeRule.onNodeWithTag("tarms_persistent_footer").assertDoesNotExist()
        composeRule.onNodeWithTag("telegram_bot_token_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("telegram_connect_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w320dp-h568dp-xxhdpi")
    fun `TelegramSetupContent supports large fontScale 1_5x in Light theme with IME open without losing action reachability`() {
        var uiState by mutableStateOf(TelegramSetupUiState())
        var hostView: android.view.View? = null
        var connectClicks = 0

        composeRule.setContent {
            hostView = LocalView.current
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 1.5f),
            ) {
                TarmsTheme(themePreference = ThemePreference.LIGHT) {
                    TelegramSetupContent(
                        state = uiState,
                        onBotTokenChanged = { uiState = uiState.copy(botTokenInput = it) },
                        onChatIdChanged = { uiState = uiState.copy(chatIdInput = it) },
                        onToggleTokenVisibility = {},
                        onConnectClick = { connectClicks++ },
                        onDisconnectClick = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        dispatchImeInsets(requireNotNull(hostView), imeBottomPx = 780)

        composeRule.onNodeWithTag("telegram_bot_token_input").performScrollTo().performTextInput("7123456789:AAFakeLargeFontScaleToken_123456")
        composeRule.onNodeWithTag("telegram_chat_id_input").performScrollTo().performTextInput("555123456")
        composeRule.onNodeWithTag("telegram_connect_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertEquals(1, connectClicks)
        assertEquals("555123456", uiState.chatIdInput)
    }
}
