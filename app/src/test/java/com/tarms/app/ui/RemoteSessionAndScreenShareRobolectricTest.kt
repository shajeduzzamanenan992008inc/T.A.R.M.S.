package com.tarms.app.ui

import android.app.Activity
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.domain.model.AuditCategory
import com.tarms.app.domain.model.AuditLogEntry
import com.tarms.app.domain.model.AuditSeverity
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.RemoteSessionState
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.domain.model.UninstallOutcome
import com.tarms.app.domain.repository.AuditLogRepository
import com.tarms.app.domain.repository.ConsentRepository
import com.tarms.app.domain.repository.PairingRepository
import com.tarms.app.domain.usecase.RevokeSessionUseCase
import com.tarms.app.presentation.screens.logs.AuditLogsViewModel
import com.tarms.app.presentation.screens.session.RemoteSessionContent
import com.tarms.app.presentation.screens.session.RemoteSessionUiState
import com.tarms.app.presentation.screens.session.RemoteSessionViewModel
import com.tarms.app.presentation.theme.TarmsTheme
import com.tarms.app.security.validation.AuthorizationDecision
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.service.NoOpScreenShareController
import com.tarms.app.service.ScreenShareState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class RemoteSessionAndScreenShareRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `RemoteSessionContent enables screen share only with active scope and triggers status, token rotate, and stop callbacks`() {
        var statusRefreshed = false
        var tokenRotated = false
        var startShareClicked = false
        var stopShareClicked = false

        val now = 20_000_000L
        var uiState by mutableStateOf(
            RemoteSessionUiState(
                consent = ConsentRecord(isAccepted = true, allowDiagnosticsSharing = true, acceptedAtEpochMs = now - 5_000L),
                pairingState = PairingState.Paired(
                    sessionId = "sess_ui_ss",
                    operatorLabel = "Enan",
                    pairedAtEpochMs = now - 1_000L,
                    expiresAtEpochMs = now + 300_000L,
                    grantedScopes = setOf(
                        ManagedScope.DIAGNOSTICS_READ_ONLY,
                        ManagedScope.SESSION_STATUS_SYNC,
                        ManagedScope.GUIDED_SCREEN_SHARE,
                    ),
                    deviceId = "dev_1",
                ),
                sessionState = RemoteSessionState(
                    isActive = true,
                    sessionId = "sess_ui_ss",
                    deviceId = "dev_1",
                    startedAtEpochMs = now,
                    expiresAtEpochMs = now + 300_000L,
                    lastHeartbeatEpochMs = now,
                    isAuthorizedByServer = true,
                    activeScopes = setOf(ManagedScope.DIAGNOSTICS_READ_ONLY),
                ),
                authorizationDecision = AuthorizationDecision.Authorized,
                effectiveRemainingSeconds = 290L,
            ),
        )

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                RemoteSessionContent(
                    state = uiState,
                    onNavigateBack = {},
                    onOpenPairing = {},
                    onOpenPermissions = {},
                    onToggleScope = {},
                    onStartSession = {},
                    onSendHeartbeat = {},
                    onRefreshSessionStatus = { statusRefreshed = true },
                    onRefreshSessionToken = { tokenRotated = true },
                    onRequestScreenShare = { startShareClicked = true },
                    onStopScreenShare = { stopShareClicked = true },
                    onStopSession = {},
                    onRevokeEverything = {},
                    onApproveDiagnostic = {},
                    onDenyDiagnostic = {},
                )
            }
        }

        composeRule.onNodeWithTag("session_refresh_status_button").performScrollTo().performClick()
        assertTrue(statusRefreshed)
        composeRule.onNodeWithTag("session_refresh_token_button").performScrollTo().performClick()
        assertTrue(tokenRotated)

        // Screen share disabled until GUIDED_SCREEN_SHARE is active in session
        composeRule.onNodeWithTag("session_start_screenshare_button").performScrollTo().assertIsNotEnabled()

        // Enable GUIDED_SCREEN_SHARE scope -> Start button enabled
        uiState = uiState.copy(
            sessionState = uiState.sessionState.copy(
                activeScopes = setOf(ManagedScope.DIAGNOSTICS_READ_ONLY, ManagedScope.GUIDED_SCREEN_SHARE),
            ),
        )
        composeRule.onNodeWithTag("session_start_screenshare_button").performScrollTo().assertIsEnabled().performClick()
        assertTrue(startShareClicked)

        // Active sharing shows Stop Screen Share Immediately button
        uiState = uiState.copy(
            screenShareState = ScreenShareState(
                isSharing = true,
                sessionId = "sess_ui_ss",
                statusText = "Guided screen share active.",
            ),
        )
        composeRule.onNodeWithTag("session_stop_screenshare_button").performScrollTo().assertIsDisplayed().performClick()
        assertTrue(stopShareClicked)
    }

    @Test
    fun `RemoteSessionViewModel gates MediaProjection consent and stops sharing on emergency revoke`() = runTest(testDispatcher) {
        val now = 30_000_000L
        val clock = object : TimeProvider {
            override fun nowEpochMs(): Long = now
        }
        val consentFlow = MutableStateFlow(ConsentRecord(isAccepted = true, allowDiagnosticsSharing = true, acceptedAtEpochMs = now))
        val consentRepo = object : ConsentRepository {
            override val consentRecord: Flow<ConsentRecord> = consentFlow
            override suspend fun acceptConsent(allowDiagnostics: Boolean, allowSessionNotifications: Boolean) {}
            override suspend fun updateDiagnosticsOptIn(enabled: Boolean) {}
            override suspend fun updateSessionNotificationsOptIn(enabled: Boolean) {}
            override suspend fun revokeAllConsent() { consentFlow.value = ConsentRecord(isAccepted = false) }
        }
        val pairingFlow = MutableStateFlow<PairingState>(
            PairingState.Paired(
                sessionId = "sess_vm_1",
                operatorLabel = "Enan",
                pairedAtEpochMs = now,
                expiresAtEpochMs = now + 600_000L,
                grantedScopes = setOf(ManagedScope.DIAGNOSTICS_READ_ONLY, ManagedScope.GUIDED_SCREEN_SHARE),
                deviceId = "dev_vm",
            ),
        )
        val sessionFlow = MutableStateFlow(
            RemoteSessionState(
                isActive = true,
                sessionId = "sess_vm_1",
                deviceId = "dev_vm",
                startedAtEpochMs = now,
                expiresAtEpochMs = now + 600_000L,
                lastHeartbeatEpochMs = now,
                isAuthorizedByServer = true,
                activeScopes = setOf(ManagedScope.DIAGNOSTICS_READ_ONLY, ManagedScope.GUIDED_SCREEN_SHARE),
            ),
        )
        val shareEvents = mutableListOf<Boolean>()
        val pairingRepo = object : PairingRepository {
            override val pairingState: Flow<PairingState> = pairingFlow
            override val remoteSessionState: Flow<RemoteSessionState> = sessionFlow
            override suspend fun savePairingState(state: PairingState) { pairingFlow.value = state }
            override suspend fun verifyWithBackend(code: String, operatorHint: String) = AppResult.Failure("NA", "NA")
            override suspend fun revokePairing(reason: String) {
                pairingFlow.value = PairingState.Revoked(now, reason)
                sessionFlow.value = RemoteSessionState(isActive = false, statusMessage = reason)
            }
            override suspend fun startSupportSession(scopes: Set<ManagedScope>) = AppResult.Success(sessionFlow.value)
            override suspend fun stopSupportSession(reason: String) {
                sessionFlow.value = RemoteSessionState(isActive = false, statusMessage = reason)
            }
            override suspend fun reportScreenShareState(active: Boolean): AppResult<Unit> {
                shareEvents += active
                return AppResult.Success(Unit)
            }
        }
        val controller = NoOpScreenShareController()
        val viewModel = RemoteSessionViewModel(
            consentRepository = consentRepo,
            pairingRepository = pairingRepo,
            revokeSessionUseCase = RevokeSessionUseCase(pairingRepo),
            screenShareController = controller,
            securityValidator = SecurityValidator(),
            timeProvider = clock,
        )
        val collectJob = launch { viewModel.uiState.collect() }
        runCurrent()

        // Cancelled consent does not start sharing
        viewModel.onScreenShareConsentResult(Activity.RESULT_CANCELED, null)
        runCurrent()
        assertFalse(controller.state.value.isSharing)
        assertTrue(viewModel.uiState.value.isErrorFeedback)

        // Granted consent starts sharing and syncs state=true
        viewModel.onScreenShareConsentResult(Activity.RESULT_OK, Intent())
        runCurrent()
        assertTrue(controller.state.value.isSharing)
        assertEquals(listOf(true), shareEvents)

        // Emergency revoke stops screen share + session + pairing
        viewModel.revokeEverything()
        runCurrent()
        assertFalse(controller.state.value.isSharing)
        assertFalse(sessionFlow.value.isActive)
        assertTrue(pairingFlow.value is PairingState.Revoked)

        collectJob.cancel()
        runCurrent()
    }

    @Test
    fun `AuditLogsViewModel filters by category and clear preserves SECURITY_ALERT entries`() = runTest(testDispatcher) {
        val logsFlow = MutableStateFlow(
            listOf(
                AuditLogEntry("1", 10L, AuditCategory.PAIRING, AuditSeverity.SECURITY_ALERT, "Alert", "Detail"),
                AuditLogEntry("2", 9L, AuditCategory.SESSION, AuditSeverity.INFO, "Info", "Detail"),
                AuditLogEntry("3", 8L, AuditCategory.CONNECTION, AuditSeverity.WARNING, "Warn", "Detail"),
            ),
        )
        val repo = object : AuditLogRepository {
            override val logs: Flow<List<AuditLogEntry>> = logsFlow
            override suspend fun append(category: AuditCategory, severity: AuditSeverity, title: String, detail: String) {}
            override suspend fun clearNonSecurityLogs() {
                logsFlow.value = logsFlow.value.filter { it.severity == AuditSeverity.SECURITY_ALERT }
            }
        }
        val vm = AuditLogsViewModel(repo)
        val job = launch { vm.uiState.collect() }
        advanceUntilIdle()
        assertEquals(3, vm.uiState.value.visibleEntries.size)

        vm.selectCategory(AuditCategory.SESSION)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.visibleEntries.size)
        assertEquals("2", vm.uiState.value.visibleEntries.first().id)

        vm.selectCategory(null)
        vm.clearNonSecurityLogs()
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.allEntriesCount)
        assertEquals(AuditSeverity.SECURITY_ALERT, vm.uiState.value.visibleEntries.first().severity)
        job.cancel()
    }

    @Test
    fun `RemoteSessionViewModel recovers cleanly and reports REJECTED_INVALID when uninstall launcher fails`() = runTest(testDispatcher) {
        val reportedOutcomes = mutableListOf<Pair<String, UninstallOutcome>>()
        val pairingRepo = object : PairingRepository {
            override val pairingState: Flow<PairingState> = MutableStateFlow(PairingState.Unpaired)
            override val remoteSessionState: Flow<RemoteSessionState> = MutableStateFlow(RemoteSessionState())
            override suspend fun savePairingState(state: PairingState) {}
            override suspend fun verifyWithBackend(code: String, operatorHint: String) = AppResult.Failure("NA", "NA")
            override suspend fun revokePairing(reason: String) {}
            override suspend fun startSupportSession(scopes: Set<ManagedScope>) = AppResult.Failure("NA", "NA")
            override suspend fun stopSupportSession(reason: String) {}
            override suspend fun reportUninstallOutcome(
                requestId: String,
                outcome: UninstallOutcome,
                detail: String,
            ): AppResult<Unit> {
                reportedOutcomes += requestId to outcome
                return AppResult.Success(Unit)
            }
        }
        val viewModel = RemoteSessionViewModel(
            consentRepository = object : ConsentRepository {
                override val consentRecord: Flow<ConsentRecord> = MutableStateFlow(ConsentRecord(isAccepted = true))
                override suspend fun acceptConsent(allowDiagnostics: Boolean, allowSessionNotifications: Boolean) {}
                override suspend fun updateDiagnosticsOptIn(enabled: Boolean) {}
                override suspend fun updateSessionNotificationsOptIn(enabled: Boolean) {}
                override suspend fun revokeAllConsent() {}
            },
            pairingRepository = pairingRepo,
            revokeSessionUseCase = RevokeSessionUseCase(pairingRepo),
            screenShareController = NoOpScreenShareController(),
            securityValidator = SecurityValidator(),
            timeProvider = object : TimeProvider {
                override fun nowEpochMs(): Long = 40_000_000L
            },
        )
        val job = launch { viewModel.uiState.collect() }
        runCurrent()

        viewModel.onSystemUninstallLaunchFailed("uninst_err_1", "No Activity found to handle Intent")
        runCurrent()

        assertTrue(viewModel.uiState.value.isErrorFeedback)
        assertTrue(viewModel.uiState.value.feedbackMessage.orEmpty().contains("remains installed"))
        assertEquals(listOf("uninst_err_1" to UninstallOutcome.REJECTED_INVALID), reportedOutcomes)
        job.cancel()
        runCurrent()
    }
}
