package com.tarms.app.ui

import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
                    onOpenBackendSettings = {},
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
        assertTrue(chatBounds.top >= tokenBounds.bottom)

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
                    onOpenBackendSettings = {},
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
                    onOpenBackendSettings = {},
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
}
