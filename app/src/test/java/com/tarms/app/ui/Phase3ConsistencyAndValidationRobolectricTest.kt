package com.tarms.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.AppSettings
import com.tarms.app.domain.model.AuditCategory
import com.tarms.app.domain.model.AuditLogEntry
import com.tarms.app.domain.model.AuditSeverity
import com.tarms.app.domain.model.ConnectionState
import com.tarms.app.domain.model.ConnectionStatusSnapshot
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.DeviceRegistrationSummary
import com.tarms.app.domain.model.DeviceSnapshot
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.NetworkTransport
import com.tarms.app.domain.model.PairingCode
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.RemoteSessionState
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.domain.repository.AuditLogRepository
import com.tarms.app.domain.repository.ConnectionRepository
import com.tarms.app.domain.repository.ConsentRepository
import com.tarms.app.domain.repository.DiagnosticsRepository
import com.tarms.app.domain.repository.PairingRepository
import com.tarms.app.domain.repository.SettingsRepository
import com.tarms.app.domain.repository.TelegramConnectionRepository
import com.tarms.app.domain.usecase.RevokeSessionUseCase
import com.tarms.app.presentation.animation.TarmsShutdownAnimation
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSErrorState
import com.tarms.app.presentation.screens.connection.ConnectionStatusContent
import com.tarms.app.presentation.screens.connection.ConnectionUiState
import com.tarms.app.presentation.screens.connection.ConnectionViewModel
import com.tarms.app.presentation.screens.dashboard.DashboardContent
import com.tarms.app.presentation.screens.dashboard.DashboardUiState
import com.tarms.app.presentation.screens.dashboard.DashboardViewModel
import com.tarms.app.presentation.screens.session.RemoteSessionContent
import com.tarms.app.presentation.screens.session.RemoteSessionUiState
import com.tarms.app.presentation.theme.TarmsTheme
import com.tarms.app.security.validation.AuthorizationDecision
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class Phase3ConsistencyAndValidationRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleSnapshot() = DeviceSnapshot(
        manufacturer = "Google",
        model = "Pixel 9 Pro",
        androidRelease = "15",
        sdkInt = 35,
        securityPatch = "2026-01-05",
        primaryAbi = "arm64-v8a",
        totalRamMb = 12_288L,
        usedRamMb = 5_120L,
        availableRamMb = 7_168L,
        totalStorageGb = 256.0,
        availableStorageGb = 192.0,
        batteryPercent = 86,
        isCharging = true,
        networkTransport = NetworkTransport.WIFI,
        capturedAtEpochMs = 1_700_000_000_000L,
    )

    @Test
    @Config(sdk = [35], qualifiers = "w320dp-h568dp-xxhdpi")
    fun `TARMSActionRow stacks vertically under 320dp and large accessibility fontScale without overlapping`() {
        val uiState = ConnectionUiState(
            snapshot = ConnectionStatusSnapshot(
                backendBaseUrl = "https://remote-gateway.tarms-enterprise.example.com:8443/v1",
                networkTransport = NetworkTransport.WIFI,
                connectionState = ConnectionState.Connected("remote-gateway.tarms-enterprise.example.com", 42L, 1_700_000_000_000L),
            ),
            endpointInput = "https://remote-gateway.tarms-enterprise.example.com:8443/v1",
        )

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 1.5f),
            ) {
                TarmsTheme(themePreference = ThemePreference.DARK) {
                    ConnectionStatusContent(
                        state = uiState,
                        onNavigateBack = {},
                        onEndpointChanged = {},
                        onSaveEndpoint = {},
                        onCheckHealth = {},
                    )
                }
            }
        }

        val checkNode = composeRule.onNodeWithTag("connection_check_health_button")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.waitForIdle()
        val saveBounds = composeRule.onNodeWithTag("connection_save_button")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val checkBounds = checkNode.getUnclippedBoundsInRoot()

        assertTrue(
            "Expected TARMSActionRow to stack vertically under fontScale=1.5 on 320dp width (saveBottom=${saveBounds.bottom}, checkTop=${checkBounds.top})",
            checkBounds.top >= saveBounds.bottom,
        )
    }

    @Test
    @Config(sdk = [35], qualifiers = "w1024dp-h768dp-xhdpi")
    fun `DashboardContent and RemoteSessionContent render cleanly on tablet width with side-by-side TARMSActionRow`() {
        val uiState = DashboardUiState(
            consent = ConsentRecord(isAccepted = true, acceptedAtEpochMs = 1_000L),
            pairingState = PairingState.Paired(
                sessionId = "sess_tablet",
                operatorLabel = "Enan",
                pairedAtEpochMs = 1_000L,
                expiresAtEpochMs = 600_000L,
                grantedScopes = setOf(ManagedScope.DIAGNOSTICS_READ_ONLY),
                deviceId = "dev_tablet",
            ),
            sessionState = RemoteSessionState(
                isActive = true,
                sessionId = "sess_tablet",
                isAuthorizedByServer = true,
                activeScopes = setOf(ManagedScope.DIAGNOSTICS_READ_ONLY),
            ),
            connection = ConnectionStatusSnapshot(
                backendBaseUrl = "https://tarms.example",
                networkTransport = NetworkTransport.WIFI,
                connectionState = ConnectionState.Connected("tarms.example", 19L, 2_000L),
            ),
            telegramStatus = TelegramConnectionStatus.Disconnected(),
            deviceSnapshot = sampleSnapshot(),
            isLoadingDiagnostics = false,
        )

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                DashboardContent(
                    state = uiState,
                    onRefreshDiagnostics = {},
                    onEmergencyRevoke = {},
                    onOpenPairing = {},
                    onOpenSession = {},
                    onOpenDeviceInfo = {},
                    onOpenPermissions = {},
                    onOpenConnection = {},
                    onOpenAuditLogs = {},
                    onOpenTelegramSetup = {},
                )
            }
        }

        val primaryBounds = composeRule.onNodeWithTag("dashboard_telegram_primary_button")
            .performScrollTo()
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val revokeBounds = composeRule.onNodeWithTag("dashboard_revoke_button")
            .performScrollTo()
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()

        assertTrue(
            "Expected TARMSActionRow side-by-side alignment on tablet width",
            revokeBounds.left >= primaryBounds.right,
        )
    }

    @Test
    @Config(sdk = [35], qualifiers = "w640dp-h360dp-xxhdpi")
    fun `RemoteSessionContent adapts to compact landscape orientation without clipping active screen share controls`() {
        val now = 10_000_000L
        val sessionState = RemoteSessionUiState(
            consent = ConsentRecord(isAccepted = true, acceptedAtEpochMs = now),
            pairingState = PairingState.Paired(
                sessionId = "sess_land",
                operatorLabel = "Enan",
                pairedAtEpochMs = now,
                expiresAtEpochMs = now + 300_000L,
                grantedScopes = setOf(ManagedScope.GUIDED_SCREEN_SHARE),
                deviceId = "dev_1",
            ),
            sessionState = RemoteSessionState(
                isActive = true,
                sessionId = "sess_land",
                isAuthorizedByServer = true,
                activeScopes = setOf(ManagedScope.GUIDED_SCREEN_SHARE),
            ),
            authorizationDecision = AuthorizationDecision.Authorized,
            feedbackMessage = "Landscape session active.",
        )

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                RemoteSessionContent(
                    state = sessionState,
                    onNavigateBack = {},
                    onOpenPairing = {},
                    onOpenPermissions = {},
                    onToggleScope = {},
                    onStartSession = {},
                    onSendHeartbeat = {},
                    onStopSession = {},
                    onRevokeEverything = {},
                    onApproveDiagnostic = {},
                    onDenyDiagnostic = {},
                )
            }
        }

        composeRule.onNodeWithTag("session_screenshare_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("session_feedback_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `TARMSErrorState exposes polite LiveRegion semantics and TARMSButton loading state disables double clicks`() {
        var clicks = 0
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                TARMSErrorState(
                    title = "Backend Offline",
                    description = "Could not verify TLS certificate chain.",
                    modifier = Modifier.testTag("error_live_region_card"),
                )
                TARMSButton(
                    label = "Verifying…",
                    onClick = { clicks++ },
                    isLoading = true,
                    loadingTestTag = "button_spinner_indicator",
                    testTag = "loading_state_button",
                )
            }
        }

        composeRule.onNodeWithTag("error_live_region_card")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))

        composeRule.onNodeWithTag("button_spinner_indicator").assertIsDisplayed()
        composeRule.onNodeWithTag("loading_state_button")
            .assertIsNotEnabled()
            .performClick()
        assertEquals(0, clicks)
    }

    @Test
    fun `TarmsShutdownAnimation blocks pointer input to underlying buttons while visible`() {
        var backgroundClicks = 0
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Button(
                        onClick = { backgroundClicks++ },
                        modifier = Modifier.testTag("underlying_action_button"),
                    ) {
                        Text("Tap Me")
                    }
                    TarmsShutdownAnimation(
                        visible = true,
                        onShutdownAnimationFinished = {},
                    )
                }
            }
        }

        composeRule.onNodeWithTag("tarms_shutdown_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("tarms_shutdown_overlay").performClick()
        assertEquals(0, backgroundClicks)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `ViewModel busy guards reject concurrent duplicate actions across ConnectionViewModel and DashboardViewModel`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        try {
            val healthGate = CompletableDeferred<Unit>()
            var healthCalls = 0
            val settingsFlow = MutableStateFlow(AppSettings(backendEndpointUrl = "https://api.tarms.example"))
            val connFlow = MutableStateFlow(
                ConnectionStatusSnapshot(
                    backendBaseUrl = "https://api.tarms.example",
                    networkTransport = NetworkTransport.WIFI,
                    connectionState = ConnectionState.Disconnected,
                ),
            )
            val connRepo = object : ConnectionRepository {
                override val connectionSnapshot: Flow<ConnectionStatusSnapshot> = connFlow
                override suspend fun checkHealth(): AppResult<ConnectionStatusSnapshot> {
                    healthCalls++
                    healthGate.await()
                    val ok = connFlow.value.copy(
                        connectionState = ConnectionState.Connected("api.tarms.example", 20L, 1_000L),
                    )
                    connFlow.value = ok
                    return AppResult.Success(ok)
                }
            }
            val settingsRepo = object : SettingsRepository {
                override val settings: Flow<AppSettings> = settingsFlow
                override suspend fun setThemePreference(preference: ThemePreference) {}
                override suspend fun setSessionTimeoutMinutes(minutes: Int) {}
                override suspend fun setTelemetryOptIn(enabled: Boolean) {}
                override suspend fun setOnboardingCompleted(completed: Boolean) {}
                override suspend fun setBackendEndpointUrl(url: String) = AppResult.Success(url)
            }
            val tgRepo = object : TelegramConnectionRepository {
                override val connectionState: Flow<TelegramConnectionStatus> =
                    MutableStateFlow(TelegramConnectionStatus.Disconnected())
                override suspend fun initializeFromStorage() = TelegramConnectionStatus.Disconnected()
                override suspend fun connect(rawBotToken: String, rawChatId: String) = AppResult.Failure("NA", "NA")
                override suspend fun verifyActiveConnection() = AppResult.Failure("NA", "NA")
                override suspend fun disconnect(reason: String) {}
            }

            val connStore = ViewModelStore()
            val connVm = ViewModelProvider(
                connStore,
                object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                        ConnectionViewModel(connRepo, settingsRepo, tgRepo) as T
                },
            )[ConnectionViewModel::class.java]

            val revokeGate = CompletableDeferred<Unit>()
            var revokeCalls = 0
            val pairingRepo = object : PairingRepository {
                override val pairingState: Flow<PairingState> = MutableStateFlow(PairingState.Unpaired)
                override val remoteSessionState: Flow<RemoteSessionState> = MutableStateFlow(RemoteSessionState())
                override val deviceRegistration: Flow<DeviceRegistrationSummary> = MutableStateFlow(DeviceRegistrationSummary())
                override suspend fun ensureDeviceRegistered() = AppResult.Failure("NA", "NA")
                override suspend fun initiatePairingOnBackend(pairingCode: PairingCode) = AppResult.Success(Unit)
                override suspend fun savePairingState(state: PairingState) {}
                override suspend fun verifyWithBackend(code: String, operatorHint: String) = AppResult.Failure("NA", "NA")
                override suspend fun refreshAuthorizationStatus() = AppResult.Success(PairingState.Unpaired)
                override suspend fun revokePairing(reason: String) {
                    revokeCalls++
                    revokeGate.await()
                }
                override suspend fun unpairDevice(reason: String) {}
                override suspend fun startSupportSession(scopes: Set<ManagedScope>) = AppResult.Failure("NA", "NA")
                override suspend fun stopSupportSession(reason: String) {}
            }
            val consentRepo = object : ConsentRepository {
                override val consentRecord: Flow<ConsentRecord> = MutableStateFlow(ConsentRecord(isAccepted = true))
                override suspend fun acceptConsent(allowDiagnostics: Boolean, allowSessionNotifications: Boolean) {}
                override suspend fun updateDiagnosticsOptIn(enabled: Boolean) {}
                override suspend fun updateSessionNotificationsOptIn(enabled: Boolean) {}
                override suspend fun revokeAllConsent() {}
            }
            val auditRepo = object : AuditLogRepository {
                override val logs: Flow<List<AuditLogEntry>> = MutableStateFlow(emptyList())
                override suspend fun append(category: AuditCategory, severity: AuditSeverity, title: String, detail: String) {}
                override suspend fun clearNonSecurityLogs() {}
            }
            val diagRepo = object : DiagnosticsRepository {
                override suspend fun getDeviceSnapshot() = AppResult.Success(sampleSnapshot())
            }

            val dashStore = ViewModelStore()
            val dashVm = ViewModelProvider(
                dashStore,
                object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                        DashboardViewModel(
                            consentRepo,
                            pairingRepo,
                            connRepo,
                            tgRepo,
                            auditRepo,
                            diagRepo,
                            RevokeSessionUseCase(pairingRepo),
                        ) as T
                },
            )[DashboardViewModel::class.java]

            val j1 = backgroundScope.launch { connVm.uiState.collect() }
            val j2 = backgroundScope.launch { dashVm.uiState.collect() }
            try {
                runCurrent()

                // Double-tap checkHealth while first request is in-flight
                connVm.checkHealth()
                connVm.checkHealth()
                runCurrent()
                assertTrue(connVm.uiState.value.isBusy)
                assertEquals(1, healthCalls)
                healthGate.complete(Unit)
                runCurrent()
                assertFalse(connVm.uiState.value.isBusy)

                // Double-tap emergencyRevoke while first revoke is in-flight
                dashVm.emergencyRevoke()
                dashVm.emergencyRevoke()
                runCurrent()
                assertTrue(dashVm.uiState.value.isRevoking)
                assertEquals(1, revokeCalls)
                revokeGate.complete(Unit)
                runCurrent()
                assertFalse(dashVm.uiState.value.isRevoking)
            } finally {
                j1.cancel()
                j2.cancel()
                connStore.clear()
                dashStore.clear()
                runCurrent()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }
}
