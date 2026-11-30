package com.tarms.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.DeviceRegistrationSummary
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.PairingCode
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.PendingDiagnosticRequest
import com.tarms.app.domain.model.RemoteSessionState
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.presentation.screens.pairing.PairingContent
import com.tarms.app.presentation.screens.pairing.PairingUiState
import com.tarms.app.presentation.screens.session.RemoteSessionContent
import com.tarms.app.presentation.screens.session.RemoteSessionUiState
import com.tarms.app.presentation.theme.TarmsTheme
import com.tarms.app.security.validation.AuthorizationDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class Phase3UiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `PairingContent renders Keystore identity, pairing attempts, and triggers Unpair confirmation flow`() {
        var unpairDialogOpened = false
        var unpairConfirmed = false
        var uiState by mutableStateOf(
            PairingUiState(
                pairingState = PairingState.CodeGenerated(
                    pairingCode = PairingCode("ABCD-2345", 1_000L, 301_000L, codeId = "c1", maxAttempts = 3),
                    attemptsUsed = 1,
                    maxAttempts = 3,
                    backendInitiated = true,
                ),
                consent = ConsentRecord(isAccepted = true, acceptedAtEpochMs = 500L),
                deviceRegistration = DeviceRegistrationSummary(
                    deviceId = "dev_keystore_1234",
                    publicKeyFingerprint = "11:22:33:44",
                    isRegistered = true,
                ),
                localDeviceId = "dev_keystore_1234",
                localKeyFingerprint = "11:22:33:44",
                backendConfigured = true,
                remainingSeconds = 240L,
            ),
        )

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                PairingContent(
                    state = uiState,
                    onNavigateBack = {},
                    onOpenConnection = {},
                    onOpenPermissions = {},
                    onRegisterDevice = {},
                    onRefreshAuthorization = {},
                    onGenerateCode = {},
                    onCodeInputChanged = {},
                    onOperatorHintChanged = {},
                    onVerifyPairing = {},
                    onRevokePairing = {},
                    onRequestUnpair = {
                        unpairDialogOpened = true
                        uiState = uiState.copy(showUnpairDialog = true)
                    },
                    onDismissUnpair = { uiState = uiState.copy(showUnpairDialog = false) },
                    onConfirmUnpair = {
                        unpairConfirmed = true
                        uiState = uiState.copy(showUnpairDialog = false)
                    },
                )
            }
        }

        composeRule.onNodeWithTag("pairing_device_identity_card").assertIsDisplayed()
        composeRule.onNodeWithText("REGISTERED").assertIsDisplayed()
        composeRule.onNodeWithText("1 / 3").assertIsDisplayed()
        composeRule.onNodeWithTag("pairing_unpair_button").performScrollTo().performClick()
        assertTrue(unpairDialogOpened)
        composeRule.onNodeWithTag("pairing_unpair_confirm_button").assertIsDisplayed().performClick()
        assertTrue(unpairConfirmed)
    }

    @Test
    fun `RemoteSessionContent displays pending diagnostic approval card and offline heartbeat fail-closed controls`() {
        var approvedId: String? = null
        var deniedId: String? = null
        var heartbeatRetried = false

        val now = 10_000_000L
        var uiState by mutableStateOf(
            RemoteSessionUiState(
                consent = ConsentRecord(isAccepted = true, allowDiagnosticsSharing = true, acceptedAtEpochMs = now - 5_000L),
                pairingState = PairingState.Paired(
                    sessionId = "sess_ui_1",
                    operatorLabel = "Enan",
                    pairedAtEpochMs = now - 1_000L,
                    expiresAtEpochMs = now + 300_000L,
                    grantedScopes = setOf(ManagedScope.DIAGNOSTICS_READ_ONLY, ManagedScope.SESSION_STATUS_SYNC),
                    deviceId = "dev_1",
                ),
                sessionState = RemoteSessionState(
                    isActive = true,
                    sessionId = "sess_ui_1",
                    deviceId = "dev_1",
                    startedAtEpochMs = now,
                    expiresAtEpochMs = now + 300_000L,
                    lastHeartbeatEpochMs = now,
                    isAuthorizedByServer = true,
                    activeScopes = setOf(ManagedScope.DIAGNOSTICS_READ_ONLY),
                ),
                pendingDiagnosticRequest = PendingDiagnosticRequest(
                    requestId = "diag-ui-1",
                    deviceId = "dev_1",
                    sessionId = "sess_ui_1",
                    requestedScope = ManagedScope.DIAGNOSTICS_READ_ONLY,
                    reason = "Verify battery health",
                    requestedByOperator = "Enan",
                    issuedAtEpochMs = now,
                    expiresAtEpochMs = now + 60_000L,
                    serverAuthorized = true,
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
                    onSendHeartbeat = { heartbeatRetried = true },
                    onStopSession = {},
                    onRevokeEverything = {},
                    onApproveDiagnostic = { approvedId = it },
                    onDenyDiagnostic = { deniedId = it },
                )
            }
        }

        composeRule.onNodeWithTag("session_pending_diagnostic_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("session_approve_diagnostic_button").performScrollTo().performClick()
        assertEquals("diag-ui-1", approvedId)
        composeRule.onNodeWithTag("session_deny_diagnostic_button").performScrollTo().performClick()
        assertEquals("diag-ui-1", deniedId)

        // Flip to offline unverified state -> Retry Heartbeat and End Session remain accessible
        uiState = uiState.copy(
            sessionState = uiState.sessionState.copy(isAuthorizedByServer = false),
            authorizationDecision = AuthorizationDecision.Denied(
                code = "HEARTBEAT_UNVERIFIED",
                reason = "Session authorization could not be confirmed with the backend.",
            ),
        )
        composeRule.onNodeWithTag("session_resolve_gate_button").performScrollTo().performClick()
        assertTrue(heartbeatRetried)
        composeRule.onNodeWithTag("session_stop_button").performScrollTo().assertIsDisplayed()
    }
}
