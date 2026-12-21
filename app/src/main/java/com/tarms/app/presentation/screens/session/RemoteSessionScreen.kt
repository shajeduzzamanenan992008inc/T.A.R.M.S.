package com.tarms.app.presentation.screens.session

import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ScreenShare
import androidx.compose.material.icons.automirrored.outlined.StopScreenShare
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SyncLock
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.core.system.AppUninstallHelper
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.PairingState
import com.tarms.app.presentation.animation.TarmsPulseDivider
import com.tarms.app.presentation.animation.TarmsRadarSweep
import com.tarms.app.presentation.animation.tarmsStaggeredEntrance
import com.tarms.app.presentation.components.EmptyOrErrorStateCard
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSActionRow
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSErrorState
import com.tarms.app.presentation.components.TARMSExpandableCard
import com.tarms.app.presentation.components.TARMSGlassPanel
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TARMSStatusIndicator
import com.tarms.app.presentation.components.TarmsButtonStyle
import com.tarms.app.presentation.components.formatTimestamp
import com.tarms.app.presentation.theme.LocalTarmsColors
import com.tarms.app.presentation.theme.TarmsSpacing
import com.tarms.app.security.validation.AuthorizationDecision

@Composable
fun RemoteSessionScreen(
    onNavigateBack: () -> Unit,
    onOpenPairing: () -> Unit,
    onOpenPermissions: () -> Unit,
    viewModel: RemoteSessionViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        viewModel.onScreenShareConsentResult(result.resultCode, result.data)
    }

    val uninstallLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.onSystemUninstallDialogReturned()
    }

    RemoteSessionContent(
        state = state,
        onNavigateBack = onNavigateBack,
        onOpenPairing = onOpenPairing,
        onOpenPermissions = onOpenPermissions,
        onToggleScope = viewModel::toggleScope,
        onStartSession = viewModel::startSession,
        onSendHeartbeat = viewModel::sendHeartbeat,
        onRefreshSessionStatus = viewModel::refreshSessionStatus,
        onRefreshSessionToken = viewModel::refreshSessionToken,
        onRequestScreenShare = {
            val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
            val captureIntent: Intent? = manager?.createScreenCaptureIntent()
            if (captureIntent != null) {
                mediaProjectionLauncher.launch(captureIntent)
            } else {
                viewModel.onScreenShareConsentResult(android.app.Activity.RESULT_CANCELED, null)
            }
        },
        onStopScreenShare = viewModel::stopScreenShare,
        onStopSession = viewModel::stopSession,
        onRevokeEverything = viewModel::revokeEverything,
        onApproveDiagnostic = viewModel::approveDiagnosticRequest,
        onDenyDiagnostic = viewModel::denyDiagnosticRequest,
        onConfirmUninstall = { requestId ->
            runCatching {
                uninstallLauncher.launch(AppUninstallHelper.createSelfUninstallIntent(context.packageName))
            }.onSuccess {
                viewModel.prepareSystemUninstallLaunch(requestId)
            }.onFailure { error ->
                viewModel.onSystemUninstallLaunchFailed(
                    requestId = requestId,
                    reason = error.message ?: "System package installer unavailable",
                )
            }
        },
        onCancelUninstall = viewModel::cancelPendingUninstall,
        onSetApprovalSheetVisible = viewModel::setApprovalSheetVisible,
        onLoadIceConfig = viewModel::loadIceConfig,
        onStartWebRtcSignaling = viewModel::startWebRtcSignaling,
        onPollWebRtcSignaling = viewModel::pollWebRtcSignaling,
        onGenerateSignedReport = viewModel::generateSignedReport,
        onVerifyLatestReport = viewModel::verifyLatestReport,
        onRefreshAdvancedArtifacts = viewModel::refreshAdvancedArtifacts,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemoteSessionContent(
    state: RemoteSessionUiState,
    onNavigateBack: () -> Unit,
    onOpenPairing: () -> Unit,
    onOpenPermissions: () -> Unit,
    onToggleScope: (ManagedScope) -> Unit,
    onStartSession: () -> Unit,
    onSendHeartbeat: () -> Unit,
    onRefreshSessionStatus: () -> Unit = {},
    onRefreshSessionToken: () -> Unit = {},
    onRequestScreenShare: () -> Unit = {},
    onStopScreenShare: () -> Unit = {},
    onStopSession: () -> Unit,
    onRevokeEverything: () -> Unit,
    onApproveDiagnostic: (String) -> Unit,
    onDenyDiagnostic: (String) -> Unit,
    onConfirmUninstall: (String) -> Unit = {},
    onCancelUninstall: (String) -> Unit = {},
    onSetApprovalSheetVisible: (Boolean) -> Unit = {},
    onLoadIceConfig: () -> Unit = {},
    onStartWebRtcSignaling: () -> Unit = {},
    onPollWebRtcSignaling: () -> Unit = {},
    onGenerateSignedReport: () -> Unit = {},
    onVerifyLatestReport: (String) -> Unit = {},
    onRefreshAdvancedArtifacts: () -> Unit = {},
) {
    val isAuthorized = state.authorizationDecision is AuthorizationDecision.Authorized
    val extended = LocalTarmsColors.current

    val (badgeLabel, badgeTone) = when {
        state.sessionState.isActive && state.sessionState.isAuthorizedByServer -> "SESSION LIVE" to StatusTone.SUCCESS
        state.sessionState.isActive && !state.sessionState.isAuthorizedByServer -> "UNVERIFIED" to StatusTone.ERROR
        isAuthorized -> "AUTHORIZED" to StatusTone.INFO
        else -> "LOCKED (FAIL-CLOSED)" to StatusTone.WARNING
    }

    if (state.showApprovalSheet && isAuthorized && !state.sessionState.isActive) {
        SupportApprovalModalSheet(
            pairing = state.pairingState as? PairingState.Paired,
            selectedScopes = state.selectedScopes,
            remainingSeconds = state.effectiveRemainingSeconds,
            onDismiss = { onSetApprovalSheetVisible(false) },
            onApproveStart = onStartSession,
        )
    }

    Scaffold(
        topBar = {
            TARMSAppTopBar(
                title = "Remote Support Session",
                subtitle = "CONSENT-GATED ACCESS",
                onNavigateBack = onNavigateBack,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = TarmsSpacing.screenHorizontal, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(TarmsSpacing.sectionGap),
        ) {
            HeroBannerCard(
                title = if (state.sessionState.isActive) "Active Support Session" else "Session Authorization Gate",
                subtitle = state.sessionState.statusMessage,
                badgeLabel = badgeLabel,
                badgeTone = badgeTone,
                modifier = Modifier.tarmsStaggeredEntrance(0),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TarmsRadarSweep(
                        modifier = Modifier.size(46.dp),
                        active = state.sessionState.isActive && state.sessionState.isAuthorizedByServer,
                        accentColor = if (state.sessionState.isActive && state.sessionState.isAuthorizedByServer) {
                            extended.success
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                    Text(
                        text = if (state.sessionState.isActive) {
                            "Authorized remote telemetry & guided support window active."
                        } else {
                            "Fail-closed gate enforces owner consent, pairing, and server heartbeat verification."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            when (val decision = state.authorizationDecision) {
                is AuthorizationDecision.Denied -> {
                    TARMSErrorState(
                        title = "Fail-Closed Guard Active (${decision.code})",
                        description = decision.reason,
                        actionLabel = when {
                            decision.code == "HEARTBEAT_UNVERIFIED" -> "Retry Backend Heartbeat"
                            !state.consent.isAccepted -> "Review Owner Consent"
                            else -> "Go to Secure Pairing"
                        },
                        actionTestTag = "session_resolve_gate_button",
                        modifier = Modifier.tarmsStaggeredEntrance(1),
                        onAction = {
                            when {
                                decision.code == "HEARTBEAT_UNVERIFIED" -> onSendHeartbeat()
                                !state.consent.isAccepted -> onOpenPermissions()
                                else -> onOpenPairing()
                            }
                        },
                    )
                    if (state.sessionState.isActive) {
                        TARMSActionRow(
                            first = { btnModifier ->
                                TARMSButton(
                                    label = "End Session",
                                    onClick = onStopSession,
                                    style = TarmsButtonStyle.SECONDARY,
                                    enabled = !state.isBusy,
                                    modifier = btnModifier,
                                    testTag = "session_stop_button",
                                )
                            },
                            second = { btnModifier ->
                                TARMSButton(
                                    label = "Revoke Pairing",
                                    onClick = onRevokeEverything,
                                    style = TarmsButtonStyle.DANGER,
                                    enabled = !state.isBusy,
                                    modifier = btnModifier,
                                    testTag = "session_revoke_button",
                                )
                            },
                        )
                    }
                }
                AuthorizationDecision.Authorized -> {
                    val paired = state.pairingState as? PairingState.Paired
                    TARMSGlassPanel(
                        accentColor = if (state.sessionState.isActive) extended.success else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.tarmsStaggeredEntrance(1),
                    ) {
                        TARMSSectionHeader(
                            title = "Authorized Session Credentials",
                            icon = Icons.Outlined.Lock,
                        )
                        if (paired != null) {
                            KeyValueRow(key = "Operator", value = paired.operatorLabel)
                            KeyValueRow(key = "Session ID", value = paired.sessionId.take(12) + "…", monospaceValue = true)
                            KeyValueRow(
                                key = "Session Expires",
                                value = formatTimestamp(state.sessionState.expiresAtEpochMs ?: paired.expiresAtEpochMs),
                            )
                            KeyValueRow(
                                key = "Remaining (Server Clock)",
                                value = "${state.effectiveRemainingSeconds}s",
                                monospaceValue = true,
                            )
                        }
                        if (state.sessionState.isActive) {
                            KeyValueRow(
                                key = "Server Heartbeat",
                                value = if (state.sessionState.isAuthorizedByServer) "VERIFIED" else "UNVERIFIED",
                            )
                            KeyValueRow(
                                key = "Last Heartbeat",
                                value = formatTimestamp(state.sessionState.lastHeartbeatEpochMs),
                            )
                            KeyValueRow(
                                key = "Active Scopes",
                                value = state.sessionState.activeScopes.joinToString { it.label },
                            )
                            TARMSButton(
                                label = "Send Backend Heartbeat",
                                onClick = onSendHeartbeat,
                                style = TarmsButtonStyle.SECONDARY,
                                enabled = !state.isBusy,
                                icon = Icons.Outlined.FavoriteBorder,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "session_heartbeat_button",
                            )
                            TARMSActionRow(
                                first = { btnModifier ->
                                    TARMSButton(
                                        label = "Verify Status",
                                        onClick = onRefreshSessionStatus,
                                        style = TarmsButtonStyle.SECONDARY,
                                        enabled = !state.isBusy,
                                        icon = Icons.Outlined.Refresh,
                                        modifier = btnModifier,
                                        testTag = "session_refresh_status_button",
                                    )
                                },
                                second = { btnModifier ->
                                    TARMSButton(
                                        label = "Rotate Token",
                                        onClick = onRefreshSessionToken,
                                        style = TarmsButtonStyle.SECONDARY,
                                        enabled = !state.isBusy,
                                        icon = Icons.Outlined.SyncLock,
                                        modifier = btnModifier,
                                        testTag = "session_refresh_token_button",
                                    )
                                },
                            )
                        }
                    }

                    state.pendingUninstallRequest?.let { pending ->
                        TARMSGlassPanel(
                            accentColor = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("session_pending_uninstall_card"),
                        ) {
                            TARMSSectionHeader(
                                title = "Owner-Controlled Uninstall Request",
                                subtitle = "PHYSICAL CONFIRMATION REQUIRED",
                                icon = Icons.Outlined.DeleteForever,
                                iconTint = MaterialTheme.colorScheme.error,
                            )
                            Text(
                                text = "An authorized operator requested uninstalling T.A.R.M.S. ONLY this app (${pending.targetPackageName}) can be uninstalled, and you must physically confirm in Android's system dialog. Local Android Settings > Apps > Uninstall always remains available.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            KeyValueRow(key = "Request ID", value = pending.requestId, monospaceValue = true)
                            KeyValueRow(key = "Target Package", value = pending.targetPackageName, monospaceValue = true)
                            KeyValueRow(key = "Operator", value = pending.requestedByOperator)
                            TARMSActionRow(
                                first = { btnModifier ->
                                    TARMSButton(
                                        label = "Launch System Uninstall",
                                        onClick = { onConfirmUninstall(pending.requestId) },
                                        style = TarmsButtonStyle.DANGER_FILLED,
                                        enabled = !state.isBusy,
                                        modifier = btnModifier,
                                        testTag = "session_confirm_uninstall_button",
                                    )
                                },
                                second = { btnModifier ->
                                    TARMSButton(
                                        label = "Cancel Request",
                                        onClick = { onCancelUninstall(pending.requestId) },
                                        style = TarmsButtonStyle.SECONDARY,
                                        enabled = !state.isBusy,
                                        modifier = btnModifier,
                                        testTag = "session_cancel_uninstall_button",
                                    )
                                },
                            )
                        }
                    }

                    state.pendingDiagnosticRequest?.let { pending ->
                        TARMSGlassPanel(
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("session_pending_diagnostic_card"),
                        ) {
                            TARMSSectionHeader(
                                title = "Pending Diagnostic Approval",
                                icon = Icons.Outlined.MonitorHeart,
                            )
                            Text(
                                text = "An authorized operator requested a read-only device health snapshot. Approve to transmit current diagnostics or deny to block.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            KeyValueRow(key = "Request ID", value = pending.requestId, monospaceValue = true)
                            KeyValueRow(key = "Operator", value = pending.requestedByOperator)
                            KeyValueRow(key = "Scope", value = pending.requestedScope.label)
                            KeyValueRow(key = "Reason", value = pending.reason)
                            TARMSActionRow(
                                first = { btnModifier ->
                                    TARMSButton(
                                        label = "Approve & Send",
                                        onClick = { onApproveDiagnostic(pending.requestId) },
                                        style = TarmsButtonStyle.PRIMARY,
                                        enabled = !state.isBusy,
                                        modifier = btnModifier,
                                        testTag = "session_approve_diagnostic_button",
                                    )
                                },
                                second = { btnModifier ->
                                    TARMSButton(
                                        label = "Deny",
                                        onClick = { onDenyDiagnostic(pending.requestId) },
                                        style = TarmsButtonStyle.DANGER,
                                        enabled = !state.isBusy,
                                        modifier = btnModifier,
                                        testTag = "session_deny_diagnostic_button",
                                    )
                                },
                            )
                        }
                    }

                    TARMSCard(modifier = Modifier.tarmsStaggeredEntrance(2)) {
                        TARMSSectionHeader(
                            title = "Permitted Session Scopes",
                            icon = Icons.Outlined.Shield,
                            trailing = if (!state.sessionState.isActive) {
                                {
                                    TARMSButton(
                                        label = "Review Sheet",
                                        onClick = { onSetApprovalSheetVisible(true) },
                                        style = TarmsButtonStyle.SUBTLE,
                                        testTag = "session_open_approval_sheet_button",
                                    )
                                }
                            } else {
                                null
                            },
                        )
                        ManagedScope.entries.forEach { scope ->
                            val grantedByBackend = paired?.grantedScopes?.contains(scope) == true
                            val checked = scope in state.selectedScopes && grantedByBackend
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable(enabled = grantedByBackend && !state.sessionState.isActive) {
                                        onToggleScope(scope)
                                    }
                                    .padding(vertical = 4.dp)
                                    .testTag("session_scope_${scope.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = if (grantedByBackend && !state.sessionState.isActive) {
                                        { onToggleScope(scope) }
                                    } else {
                                        null
                                    },
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = scope.label, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = if (grantedByBackend) scope.description else "Not granted for the current pairing.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        TARMSActionRow(
                            first = { btnModifier ->
                                if (!state.sessionState.isActive) {
                                    TARMSButton(
                                        label = "Start Session",
                                        onClick = onStartSession,
                                        enabled = !state.isBusy && state.selectedScopes.isNotEmpty(),
                                        modifier = btnModifier,
                                        testTag = "session_start_button",
                                    )
                                } else {
                                    TARMSButton(
                                        label = "End Session",
                                        onClick = onStopSession,
                                        enabled = !state.isBusy,
                                        modifier = btnModifier,
                                        testTag = "session_stop_button",
                                    )
                                }
                            },
                            second = { btnModifier ->
                                TARMSButton(
                                    label = "Revoke Pairing",
                                    onClick = onRevokeEverything,
                                    style = TarmsButtonStyle.DANGER,
                                    enabled = !state.isBusy,
                                    modifier = btnModifier,
                                    testTag = "session_revoke_button",
                                )
                            },
                        )
                    }
                }
            }

            val canStartScreenShare = isAuthorized &&
                state.sessionState.isActive &&
                state.sessionState.isAuthorizedByServer &&
                ManagedScope.GUIDED_SCREEN_SHARE in state.sessionState.activeScopes &&
                !state.isBusy

            TarmsPulseDivider()

            TARMSCard(
                highlighted = state.screenShareState.isSharing,
                accentColor = if (state.screenShareState.isSharing) extended.success else MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .tarmsStaggeredEntrance(3)
                    .testTag("session_screenshare_card"),
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(end = 8.dp),
                    ) {
                        Icon(
                            imageVector = if (state.screenShareState.isSharing) {
                                Icons.AutoMirrored.Outlined.StopScreenShare
                            } else {
                                Icons.AutoMirrored.Outlined.ScreenShare
                            },
                            contentDescription = null,
                            tint = if (state.screenShareState.isSharing) extended.success else MaterialTheme.colorScheme.primary,
                        )
                        Text(text = "Guided Screen Share", style = MaterialTheme.typography.titleMedium)
                    }
                    TARMSStatusIndicator(
                        label = if (state.screenShareState.isSharing) "SHARING" else "OFF",
                        tone = if (state.screenShareState.isSharing) StatusTone.SUCCESS else StatusTone.NEUTRAL,
                        pulse = state.screenShareState.isSharing,
                    )
                }
                Text(
                    text = state.screenShareState.statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.screenShareState.isSharing && (!state.screenShareState.captureResolution.isNullOrBlank() || state.screenShareState.capturedFrames > 0L)) {
                    KeyValueRow(
                        key = "Capture Telemetry",
                        value = "${state.screenShareState.captureResolution ?: "Active"} · ${state.screenShareState.capturedFrames} frames",
                        monospaceValue = true,
                    )
                }
                state.screenShareState.lastError?.let { err ->
                    Text(text = err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                Text(
                    text = "Uses Android MediaProjection with the system consent dialog, a persistent foreground notification, and instant stop.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.screenShareState.isSharing || state.screenShareState.isPendingStart) {
                    TARMSButton(
                        label = if (state.screenShareState.isPendingStart) {
                            "Cancel Starting Screen Share"
                        } else {
                            "Stop Screen Share Immediately"
                        },
                        onClick = onStopScreenShare,
                        style = TarmsButtonStyle.DANGER_FILLED,
                        icon = Icons.AutoMirrored.Outlined.StopScreenShare,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "session_stop_screenshare_button",
                    )
                } else {
                    TARMSButton(
                        label = if (canStartScreenShare) {
                            "Start Guided Screen Share"
                        } else {
                            "Requires Active Session + Screen Share Scope"
                        },
                        onClick = onRequestScreenShare,
                        style = TarmsButtonStyle.SECONDARY,
                        enabled = canStartScreenShare,
                        icon = Icons.AutoMirrored.Outlined.ScreenShare,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "session_start_screenshare_button",
                    )
                }
            }

            WebRtcSignalingStatusCard(
                webrtcState = state.webrtcState,
                canSignal = state.sessionState.isActive && state.screenShareState.isSharing,
                isBusy = state.isBusy,
                onLoadIceConfig = onLoadIceConfig,
                onStartSignaling = onStartWebRtcSignaling,
                onPollSignaling = onPollWebRtcSignaling,
            )

            SignedReportsAndTimelineCard(
                reports = state.reports,
                lastReportVerified = state.lastReportVerified,
                timeline = state.timeline,
                isBusy = state.isBusy,
                onGenerateReport = onGenerateSignedReport,
                onVerifyReport = onVerifyLatestReport,
                onRefreshArtifacts = onRefreshAdvancedArtifacts,
            )

            TARMSExpandableCard(
                title = "Session Security Guarantees",
                subtitle = "TRANSPARENCY & EXCLUSION BOUNDARIES",
                icon = Icons.Outlined.Shield,
                testTag = "session_guarantees_expandable_card",
                modifier = Modifier.tarmsStaggeredEntrance(4),
            ) {
                Text(
                    text = "Remote input injection, accessibility auto-approval, silent recording, and unconsented telemetry are permanently excluded from T.A.R.M.S.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            state.feedbackMessage?.let { msg ->
                EmptyOrErrorStateCard(
                    title = if (state.isErrorFeedback) "Session Guard Notice" else "Session Update",
                    description = msg,
                    isError = state.isErrorFeedback,
                    modifier = Modifier.testTag("session_feedback_card"),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
