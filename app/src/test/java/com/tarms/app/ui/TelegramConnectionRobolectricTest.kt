package com.tarms.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.AppSettings
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.domain.repository.TelegramConnectionRepository
import com.tarms.app.presentation.screens.settings.SettingsContent
import com.tarms.app.presentation.screens.settings.SettingsUiState
import com.tarms.app.presentation.screens.splash.SplashDestination
import com.tarms.app.presentation.screens.splash.SplashViewModel
import com.tarms.app.presentation.screens.telegramsetup.TelegramSetupContent
import com.tarms.app.presentation.screens.telegramsetup.TelegramSetupUiState
import com.tarms.app.presentation.theme.TarmsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class TelegramConnectionRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeTelegramConnectionRepo(
        private val initialOnLaunch: TelegramConnectionStatus,
    ) : TelegramConnectionRepository {
        private val flow = MutableStateFlow<TelegramConnectionStatus>(TelegramConnectionStatus.Disconnected())
        override val connectionState: Flow<TelegramConnectionStatus> = flow
        override suspend fun initializeFromStorage(): TelegramConnectionStatus {
            flow.value = initialOnLaunch
            return initialOnLaunch
        }
        override suspend fun connect(rawBotToken: String, rawChatId: String): AppResult<TelegramConnectionStatus.Connected> =
            AppResult.Failure("NA", "NA")
        override suspend fun verifyActiveConnection(): AppResult<TelegramConnectionStatus.Connected> =
            AppResult.Failure("NA", "NA")
        override suspend fun disconnect(reason: String) {
            flow.value = TelegramConnectionStatus.Disconnected(reason)
        }
    }

    @Test
    fun `SplashViewModel opens TelegramSetup on first launch and Dashboard when valid connection persisted`() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            val firstLaunchSplash = SplashViewModel(
                FakeTelegramConnectionRepo(TelegramConnectionStatus.Disconnected()),
            )
            advanceUntilIdle()
            assertEquals(SplashDestination.TelegramSetup, firstLaunchSplash.destination.value)

            val returningSplash = SplashViewModel(
                FakeTelegramConnectionRepo(
                    TelegramConnectionStatus.Connected(
                        botId = 7123456789L,
                        botUsername = "tarms_bot",
                        botDisplayName = "TARMS Bot",
                        chatIdMasked = "987••••21",
                        chatTitle = "Owner",
                        chatType = "private",
                        mode = TelegramConnectionMode.DIRECT_HTTPS,
                        verifiedAtEpochMs = 1_000L,
                    ),
                ),
            )
            advanceUntilIdle()
            assertEquals(SplashDestination.Dashboard, returningSplash.destination.value)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `TelegramSetupContent displays placeholders, token visibility toggle, validation errors, and connect action`() {
        var uiState by mutableStateOf(TelegramSetupUiState())
        var connectClicks = 0

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                TelegramSetupContent(
                    state = uiState,
                    onBotTokenChanged = { uiState = uiState.copy(botTokenInput = it, validationError = null) },
                    onChatIdChanged = { uiState = uiState.copy(chatIdInput = it, validationError = null) },
                    onToggleTokenVisibility = { uiState = uiState.copy(isTokenVisible = !uiState.isTokenVisible) },
                    onConnectClick = {
                        connectClicks++
                        if (uiState.botTokenInput.isBlank() || uiState.chatIdInput.isBlank()) {
                            uiState = uiState.copy(validationError = "Enter your Telegram Bot Token and Chat ID to connect.")
                        }
                    },
                    onDisconnectClick = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Connect Your Telegram Bot").assertIsDisplayed()
        composeRule.onNodeWithText("Bot Connection Status").assertIsDisplayed()
        composeRule.onNodeWithText("DISCONNECTED").assertIsDisplayed()
        composeRule.onNodeWithTag("telegram_bot_token_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("telegram_chat_id_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("telegram_connect_button").performScrollTo().assertIsDisplayed()

        // Submit empty -> validation error rendered
        composeRule.onNodeWithTag("telegram_connect_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, connectClicks)
        composeRule.onNodeWithTag("telegram_error_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Enter your Telegram Bot Token and Chat ID to connect.").assertIsDisplayed()

        // Toggle visibility & type credentials
        composeRule.onNodeWithTag("telegram_token_visibility_toggle").performClick()
        composeRule.waitForIdle()
        assertTrue(uiState.isTokenVisible)

        composeRule.onNodeWithTag("telegram_bot_token_input").performTextInput("7123456789:AAFakeBotTokenExample_9876543210abcd")
        composeRule.onNodeWithTag("telegram_chat_id_input").performTextInput("987654321")
        composeRule.waitForIdle()
        assertEquals("7123456789:AAFakeBotTokenExample_9876543210abcd", uiState.botTokenInput)
        assertEquals("987654321", uiState.chatIdInput)

        // Connecting state disables button and shows loading indicator
        uiState = uiState.copy(
            isConnecting = true,
            connectionStatus = TelegramConnectionStatus.Connecting,
            validationError = null,
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("telegram_connecting_indicator").assertIsDisplayed()
        composeRule.onNodeWithTag("telegram_connect_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, connectClicks)
    }

    @Test
    fun `SettingsContent shows Disconnect Bot dialog with BotFather note, supports Re-verify and Reconnect in Light theme`() {
        var telegramStatus: TelegramConnectionStatus by mutableStateOf(
            TelegramConnectionStatus.Connected(
                botId = 7123456789L,
                botUsername = "tarms_guard_bot",
                botDisplayName = "TARMS Guard",
                chatIdMasked = "987••••21",
                chatTitle = "Owner Chat",
                chatType = "private",
                mode = TelegramConnectionMode.DIRECT_HTTPS,
                verifiedAtEpochMs = 1_700_000_000_000L,
            ),
        )
        var disconnectConfirmed = false
        var verifyClicks = 0
        var reconnectClicks = 0

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.LIGHT) {
                SettingsContent(
                    uiState = SettingsUiState(
                        settings = AppSettings(themePreference = ThemePreference.LIGHT),
                        telegramStatus = telegramStatus,
                    ),
                    onNavigateBack = {},
                    onThemeSelected = {},
                    onSessionTimeoutSelected = {},
                    onTelemetryOptInChanged = {},
                    onVerifyTelegram = { verifyClicks++ },
                    onOpenTelegramSetup = { reconnectClicks++ },
                    onConfirmDisconnectTelegram = { disconnectConfirmed = true },
                    onOpenPermissions = {},
                    onOpenConnection = {},
                    onOpenAbout = {},
                    onResetConsent = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("@tarms_guard_bot").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Direct HTTPS (Telegram Bot API)").assertIsDisplayed()
        composeRule.onNodeWithText("Never (until disconnected)").assertIsDisplayed()

        // Re-verify button triggers health verification
        composeRule.onNodeWithTag("settings_verify_telegram_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, verifyClicks)

        composeRule.onNodeWithTag("settings_disconnect_bot_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Confirmation dialog appears with BotFather permanent revocation guidance
        composeRule.onNodeWithTag("disconnect_bot_dialog").assertExists()
        composeRule.onNodeWithText("Disconnect Telegram Bot?").assertIsDisplayed()
        composeRule.onNodeWithText("@BotFather", substring = true).assertIsDisplayed()

        // Cancel preserves connection
        composeRule.onNodeWithTag("disconnect_bot_cancel_button").performClick()
        composeRule.waitForIdle()
        assertFalse(disconnectConfirmed)

        // Confirm triggers disconnect callback
        composeRule.onNodeWithTag("settings_disconnect_bot_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("disconnect_bot_confirm_button").performClick()
        composeRule.waitForIdle()
        assertTrue(disconnectConfirmed)

        // Failed / revoked token state renders Reconnect Bot flow
        telegramStatus = TelegramConnectionStatus.Failed(
            code = "TOKEN_REVOKED_OR_INVALID",
            message = "Token was revoked in @BotFather.",
            isTokenRevokedOrExpired = true,
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_reconnect_telegram_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, reconnectClicks)
    }

    @Test
    @Config(sdk = [35], qualifiers = "w320dp-h568dp-xxhdpi")
    fun `TelegramSetupContent remains scrollable and interactive on small compact screens`() {
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                TelegramSetupContent(
                    state = TelegramSetupUiState(),
                    onBotTokenChanged = {},
                    onChatIdChanged = {},
                    onToggleTokenVisibility = {},
                    onConnectClick = {},
                    onDisconnectClick = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("telegram_bot_token_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("telegram_chat_id_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("telegram_connect_button").performScrollTo().assertIsDisplayed()
        // No pairing/activation/expiration controls or optional proxy setup steps on the connect screen
        composeRule.onNodeWithText("How Verification & Encryption Work").assertDoesNotExist()
        composeRule.onNodeWithTag("telegram_open_proxy_settings_button").assertDoesNotExist()
    }

    @Test
    fun `TelegramSetupViewModel prevents duplicate submits, retains input on error, clears input and routes on success`() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            var currentGate = kotlinx.coroutines.CompletableDeferred<AppResult<TelegramConnectionStatus.Connected>>()
            val repo = object : TelegramConnectionRepository {
                private val flow = MutableStateFlow<TelegramConnectionStatus>(TelegramConnectionStatus.Disconnected())
                var connectCalls = 0
                override val connectionState: Flow<TelegramConnectionStatus> = flow
                override suspend fun initializeFromStorage() = flow.value
                override suspend fun connect(rawBotToken: String, rawChatId: String): AppResult<TelegramConnectionStatus.Connected> {
                    connectCalls++
                    val res = currentGate.await()
                    if (res is AppResult.Success) {
                        flow.value = res.data
                    } else if (res is AppResult.Failure) {
                        flow.value = TelegramConnectionStatus.Failed(res.code, res.message)
                    }
                    return res
                }
                override suspend fun verifyActiveConnection(): AppResult<TelegramConnectionStatus.Connected> =
                    AppResult.Failure("NA", "NA")
                override suspend fun disconnect(reason: String) {
                    flow.value = TelegramConnectionStatus.Disconnected(reason)
                }
            }
            val pairingRepo = object : com.tarms.app.domain.repository.PairingRepository {
                override val pairingState: Flow<com.tarms.app.domain.model.PairingState> =
                    MutableStateFlow(com.tarms.app.domain.model.PairingState.Unpaired)
                override val remoteSessionState: Flow<com.tarms.app.domain.model.RemoteSessionState> =
                    MutableStateFlow(com.tarms.app.domain.model.RemoteSessionState())
                override suspend fun savePairingState(state: com.tarms.app.domain.model.PairingState) {}
                override suspend fun verifyWithBackend(code: String, operatorHint: String) =
                    AppResult.Failure("NA", "NA")
                override suspend fun revokePairing(reason: String) {}
                override suspend fun startSupportSession(scopes: Set<com.tarms.app.domain.model.ManagedScope>) =
                    AppResult.Failure("NA", "NA")
                override suspend fun stopSupportSession(reason: String) {}
            }
            val vm = com.tarms.app.presentation.screens.telegramsetup.TelegramSetupViewModel(
                telegramConnectionRepository = repo,
                connectTelegramBotUseCase = com.tarms.app.domain.usecase.ConnectTelegramBotUseCase(
                    com.tarms.app.security.validation.SecurityValidator(),
                    repo,
                ),
                disconnectTelegramBotUseCase = com.tarms.app.domain.usecase.DisconnectTelegramBotUseCase(
                    repo,
                    pairingRepo,
                ),
            )
            val collectJob = backgroundScope.launch { vm.uiState.collect { } }

            vm.onBotTokenChanged("7123456789:AAFakeBotTokenExample_9876543210abcd")
            vm.onChatIdChanged("987654321")
            advanceUntilIdle()

            var navigated = 0
            vm.connectBot { navigated++ }
            vm.connectBot { navigated++ } // Duplicate call while connecting must be ignored
            advanceUntilIdle()
            assertEquals(1, repo.connectCalls)

            // Fail first attempt -> inputs retained, validation error shown, no navigation
            currentGate.complete(AppResult.Failure("CHAT_INACCESSIBLE", "Chat not reachable"))
            advanceUntilIdle()
            assertEquals(0, navigated)
            assertEquals("Chat not reachable", vm.uiState.value.validationError)
            assertEquals("987654321", vm.uiState.value.chatIdInput)

            // Retry with success -> inputs cleared and navigates to Dashboard
            currentGate = kotlinx.coroutines.CompletableDeferred()
            vm.connectBot { navigated++ }
            advanceUntilIdle()
            currentGate.complete(
                AppResult.Success(
                    TelegramConnectionStatus.Connected(
                        botId = 7123456789L,
                        botUsername = "tarms_ops_bot",
                        botDisplayName = "TARMS Ops",
                        chatIdMasked = "987••••21",
                        chatTitle = "Owner",
                        chatType = "private",
                        mode = TelegramConnectionMode.DIRECT_HTTPS,
                        verifiedAtEpochMs = 2_000L,
                    ),
                ),
            )
            advanceUntilIdle()
            assertEquals(1, navigated)
            assertEquals("", vm.uiState.value.botTokenInput)
            assertEquals("", vm.uiState.value.chatIdInput)
            collectJob.cancel()
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `SettingsViewModel verifyTelegramConnection and disconnectTelegramBot coordinate session stop and navigation`() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            var verifyCalls = 0
            var disconnectCalls = 0
            var stoppedSessions = 0
            val tgRepo = object : TelegramConnectionRepository {
                private val flow = MutableStateFlow<TelegramConnectionStatus>(TelegramConnectionStatus.Disconnected())
                override val connectionState: Flow<TelegramConnectionStatus> = flow
                override suspend fun initializeFromStorage() = flow.value
                override suspend fun connect(rawBotToken: String, rawChatId: String) =
                    AppResult.Failure("NA", "NA")
                override suspend fun verifyActiveConnection(): AppResult<TelegramConnectionStatus.Connected> {
                    verifyCalls++
                    return AppResult.Failure("NA", "NA")
                }
                override suspend fun disconnect(reason: String) {
                    disconnectCalls++
                    flow.value = TelegramConnectionStatus.Disconnected(reason)
                }
            }
            val pairingRepo = object : com.tarms.app.domain.repository.PairingRepository {
                override val pairingState: Flow<com.tarms.app.domain.model.PairingState> =
                    MutableStateFlow(com.tarms.app.domain.model.PairingState.Unpaired)
                override val remoteSessionState: Flow<com.tarms.app.domain.model.RemoteSessionState> =
                    MutableStateFlow(com.tarms.app.domain.model.RemoteSessionState())
                override suspend fun savePairingState(state: com.tarms.app.domain.model.PairingState) {}
                override suspend fun verifyWithBackend(code: String, operatorHint: String) =
                    AppResult.Failure("NA", "NA")
                override suspend fun revokePairing(reason: String) {}
                override suspend fun startSupportSession(scopes: Set<com.tarms.app.domain.model.ManagedScope>) =
                    AppResult.Failure("NA", "NA")
                override suspend fun stopSupportSession(reason: String) {
                    stoppedSessions++
                }
            }
            var settingsTelemetryOptIn = false
            var consentDiagnosticsOptIn = false
            val settingsRepo = object : com.tarms.app.domain.repository.SettingsRepository {
                override val settings: Flow<AppSettings> = MutableStateFlow(AppSettings())
                override suspend fun setThemePreference(preference: ThemePreference) {}
                override suspend fun setSessionTimeoutMinutes(minutes: Int) {}
                override suspend fun setTelemetryOptIn(enabled: Boolean) { settingsTelemetryOptIn = enabled }
                override suspend fun setOnboardingCompleted(completed: Boolean) {}
                override suspend fun setBackendEndpointUrl(url: String) = AppResult.Success(url)
            }
            val consentRepo = object : com.tarms.app.domain.repository.ConsentRepository {
                override val consentRecord: Flow<com.tarms.app.domain.model.ConsentRecord> =
                    MutableStateFlow(com.tarms.app.domain.model.ConsentRecord())
                override suspend fun acceptConsent(allowDiagnostics: Boolean, allowSessionNotifications: Boolean) {}
                override suspend fun updateDiagnosticsOptIn(enabled: Boolean) { consentDiagnosticsOptIn = enabled }
                override suspend fun updateSessionNotificationsOptIn(enabled: Boolean) {}
                override suspend fun revokeAllConsent() {}
            }
            val vm = com.tarms.app.presentation.screens.settings.SettingsViewModel(
                settingsRepository = settingsRepo,
                consentRepository = consentRepo,
                telegramConnectionRepository = tgRepo,
                disconnectTelegramBotUseCase = com.tarms.app.domain.usecase.DisconnectTelegramBotUseCase(
                    tgRepo,
                    pairingRepo,
                ),
                updateConsentUseCase = com.tarms.app.domain.usecase.UpdateConsentUseCase(
                    consentRepo,
                    pairingRepo,
                    settingsRepo,
                ),
            )
            vm.setTelemetryOptIn(true)
            advanceUntilIdle()
            assertTrue(settingsTelemetryOptIn)
            assertTrue(consentDiagnosticsOptIn)

            vm.verifyTelegramConnection()
            advanceUntilIdle()
            assertEquals(1, verifyCalls)

            var onDisconnectedCalls = 0
            vm.disconnectTelegramBot { onDisconnectedCalls++ }
            advanceUntilIdle()
            assertEquals(1, stoppedSessions)
            assertEquals(1, disconnectCalls)
            assertEquals(1, onDisconnectedCalls)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `connected TelegramSetupContent shows Disconnect only behind confirmation and hides credential inputs`() {
        var uiState by mutableStateOf(
            TelegramSetupUiState(
                connectionStatus = TelegramConnectionStatus.Connected(
                    botId = 7123456789L,
                    botUsername = "tarms_guard_bot",
                    botDisplayName = "TARMS Guard",
                    chatIdMasked = "987••••21",
                    chatTitle = "Owner Chat",
                    chatType = "private",
                    mode = TelegramConnectionMode.DIRECT_HTTPS,
                    verifiedAtEpochMs = 1_700_000_000_000L,
                ),
            ),
        )
        var disconnectClicks = 0

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                TelegramSetupContent(
                    state = uiState,
                    onBotTokenChanged = {},
                    onChatIdChanged = {},
                    onToggleTokenVisibility = {},
                    onConnectClick = {},
                    onDisconnectClick = { disconnectClicks++ },
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("CONNECTED").assertIsDisplayed()
        composeRule.onNodeWithText("@tarms_guard_bot").performScrollTo().assertIsDisplayed()
        // Credentials are already saved: only the Disconnect action remains
        composeRule.onNodeWithTag("telegram_bot_token_input").assertDoesNotExist()
        composeRule.onNodeWithTag("telegram_chat_id_input").assertDoesNotExist()
        composeRule.onNodeWithTag("telegram_connect_button").assertDoesNotExist()
        composeRule.onNodeWithTag("telegram_disconnect_button").performScrollTo().assertIsDisplayed()

        // Disconnect requires explicit confirmation
        composeRule.onNodeWithTag("telegram_disconnect_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("telegram_disconnect_dialog").assertExists()
        composeRule.onNodeWithTag("telegram_disconnect_cancel_button").performClick()
        composeRule.waitForIdle()
        assertEquals(0, disconnectClicks)

        composeRule.onNodeWithTag("telegram_disconnect_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("telegram_disconnect_confirm_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, disconnectClicks)

        // After disconnect the screen returns to the credential form
        uiState = uiState.copy(connectionStatus = TelegramConnectionStatus.Disconnected("Disconnected by device owner"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("telegram_bot_token_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("telegram_connect_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("telegram_disconnect_button").assertDoesNotExist()
    }

    @Test
    fun `TelegramSetupViewModel disconnect stops support session, wipes credentials, and blocks the gateway`() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            var repoDisconnectCalls = 0
            var stoppedSessions = 0
            var lastReason = ""
            val repo = object : TelegramConnectionRepository {
                private val flow = MutableStateFlow<TelegramConnectionStatus>(
                    TelegramConnectionStatus.Connected(
                        botId = 7123456789L,
                        botUsername = "tarms_ops_bot",
                        botDisplayName = "TARMS Ops",
                        chatIdMasked = "987••••21",
                        chatTitle = "Owner",
                        chatType = "private",
                        mode = TelegramConnectionMode.DIRECT_HTTPS,
                        verifiedAtEpochMs = 2_000L,
                    ),
                )
                override val connectionState: Flow<TelegramConnectionStatus> = flow
                override suspend fun initializeFromStorage() = flow.value
                override suspend fun connect(rawBotToken: String, rawChatId: String) =
                    AppResult.Failure("NA", "NA")
                override suspend fun verifyActiveConnection(): AppResult<TelegramConnectionStatus.Connected> =
                    AppResult.Failure("NA", "NA")
                override suspend fun disconnect(reason: String) {
                    repoDisconnectCalls++
                    lastReason = reason
                    flow.value = TelegramConnectionStatus.Disconnected(reason)
                }
            }
            val pairingRepo = object : com.tarms.app.domain.repository.PairingRepository {
                override val pairingState: Flow<com.tarms.app.domain.model.PairingState> =
                    MutableStateFlow(com.tarms.app.domain.model.PairingState.Unpaired)
                override val remoteSessionState: Flow<com.tarms.app.domain.model.RemoteSessionState> =
                    MutableStateFlow(com.tarms.app.domain.model.RemoteSessionState())
                override suspend fun savePairingState(state: com.tarms.app.domain.model.PairingState) {}
                override suspend fun verifyWithBackend(code: String, operatorHint: String) =
                    AppResult.Failure("NA", "NA")
                override suspend fun revokePairing(reason: String) {}
                override suspend fun startSupportSession(scopes: Set<com.tarms.app.domain.model.ManagedScope>) =
                    AppResult.Failure("NA", "NA")
                override suspend fun stopSupportSession(reason: String) {
                    stoppedSessions++
                }
            }
            val vm = com.tarms.app.presentation.screens.telegramsetup.TelegramSetupViewModel(
                telegramConnectionRepository = repo,
                connectTelegramBotUseCase = com.tarms.app.domain.usecase.ConnectTelegramBotUseCase(
                    com.tarms.app.security.validation.SecurityValidator(),
                    repo,
                ),
                disconnectTelegramBotUseCase = com.tarms.app.domain.usecase.DisconnectTelegramBotUseCase(
                    repo,
                    pairingRepo,
                ),
            )
            val collectJob = backgroundScope.launch { vm.uiState.collect { } }
            advanceUntilIdle()
            assertTrue(vm.uiState.value.connectionStatus is TelegramConnectionStatus.Connected)

            vm.disconnectBot()
            advanceUntilIdle()

            assertEquals(1, repoDisconnectCalls)
            assertEquals(1, stoppedSessions)
            assertTrue(lastReason.isNotBlank())
            assertTrue(vm.uiState.value.connectionStatus is TelegramConnectionStatus.Disconnected)
            assertFalse(vm.uiState.value.isDisconnecting)
            assertEquals("", vm.uiState.value.botTokenInput)
            assertEquals("", vm.uiState.value.chatIdInput)
            collectJob.cancel()
        } finally {
            Dispatchers.resetMain()
        }
    }
}
