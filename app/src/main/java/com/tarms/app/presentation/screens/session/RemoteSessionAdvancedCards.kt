package com.tarms.app.presentation.screens.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.SessionTimelineItem
import com.tarms.app.domain.model.SignedDiagnosticReport
import com.tarms.app.domain.model.WebRtcSignalingState
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSActionRow
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSGlassPanel
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TARMSStatusIndicator
import com.tarms.app.presentation.components.TarmsButtonStyle
import com.tarms.app.presentation.components.formatTimestamp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportApprovalModalSheet(
    pairing: PairingState.Paired?,
    selectedScopes: Set<ManagedScope>,
    remainingSeconds: Long,
    onDismiss: () -> Unit,
    onApproveStart: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("session_approval_bottom_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TARMSSectionHeader(
                title = "Support Request Approval",
                subtitle = "EXPLICIT OWNER CONSENT",
                icon = Icons.Outlined.VerifiedUser,
            )
            KeyValueRow(key = "Operator", value = pairing?.operatorLabel ?: "Unknown Operator")
            KeyValueRow(
                key = "Requested Scopes",
                value = selectedScopes.joinToString { it.label }.ifBlank { "None selected" },
            )
            KeyValueRow(
                key = "Session Limit",
                value = "${remainingSeconds}s remaining on pairing window",
                monospaceValue = true,
            )
            Text(
                text = "Approve to activate this short-lived session with fail-closed heartbeat enforcement and instant owner revocation.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TARMSActionRow(
                first = { mod ->
                    TARMSButton(
                        label = "Approve Session",
                        onClick = onApproveStart,
                        enabled = selectedScopes.isNotEmpty(),
                        modifier = mod,
                        testTag = "session_sheet_approve_button",
                    )
                },
                second = { mod ->
                    TARMSButton(
                        label = "Decline",
                        onClick = onDismiss,
                        style = TarmsButtonStyle.DANGER,
                        modifier = mod,
                        testTag = "session_sheet_decline_button",
                    )
                },
            )
        }
    }
}

@Composable
fun WebRtcSignalingStatusCard(
    webrtcState: WebRtcSignalingState,
    canSignal: Boolean,
    isBusy: Boolean,
    onLoadIceConfig: () -> Unit,
    onStartSignaling: () -> Unit,
    onPollSignaling: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TARMSGlassPanel(modifier = modifier.testTag("session_webrtc_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TARMSSectionHeader(
                title = "WebRTC Signaling & TURN",
                subtitle = "STUN/TURN REST + SDP/ICE",
                icon = Icons.Outlined.Sensors,
                modifier = Modifier.weight(1f),
            )
            TARMSStatusIndicator(
                label = webrtcState.state,
                tone = if (webrtcState.webrtcId.isNotBlank()) StatusTone.SUCCESS else StatusTone.INFO,
            )
        }
        KeyValueRow(
            key = "TURN Relay Configured",
            value = if (webrtcState.turnConfigured) "HMAC REST Ephemeral" else "STUN-Only Fallback",
        )
        KeyValueRow(
            key = "ICE Servers Loaded",
            value = webrtcState.iceServers.size.toString(),
            monospaceValue = true,
        )
        if (webrtcState.webrtcId.isNotBlank()) {
            KeyValueRow(key = "Signaling ID", value = webrtcState.webrtcId, monospaceValue = true)
            KeyValueRow(key = "ICE Candidates", value = webrtcState.iceCandidateCount.toString(), monospaceValue = true)
        }
        Text(
            text = "Signaling & ephemeral STUN/TURN REST credentials are active. Live remote video frame relay requires linking a native WebRTC peer binary and external TURN relay.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TARMSActionRow(
            first = { mod ->
                TARMSButton(
                    label = "Load ICE Config",
                    onClick = onLoadIceConfig,
                    style = TarmsButtonStyle.SECONDARY,
                    enabled = !isBusy,
                    modifier = mod,
                    testTag = "session_webrtc_ice_button",
                )
            },
            second = { mod ->
                TARMSButton(
                    label = if (webrtcState.webrtcId.isBlank()) "Send SDP Offer" else "Poll Signaling",
                    onClick = if (webrtcState.webrtcId.isBlank()) onStartSignaling else onPollSignaling,
                    style = TarmsButtonStyle.SECONDARY,
                    enabled = !isBusy && (canSignal || webrtcState.webrtcId.isNotBlank()),
                    modifier = mod,
                    testTag = "session_webrtc_signal_button",
                )
            },
        )
    }
}

@Composable
fun SignedReportsAndTimelineCard(
    reports: List<SignedDiagnosticReport>,
    lastReportVerified: Boolean?,
    timeline: List<SessionTimelineItem>,
    isBusy: Boolean,
    onGenerateReport: () -> Unit,
    onVerifyReport: (String) -> Unit,
    onRefreshArtifacts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TARMSCard(modifier = modifier.testTag("session_reports_timeline_card")) {
        TARMSSectionHeader(
            title = "Signed Reports & Timeline",
            subtitle = "ECDSA P-256 + SESSION AUDIT",
            icon = Icons.Outlined.Description,
            trailing = {
                TARMSButton(
                    label = "Refresh",
                    onClick = onRefreshArtifacts,
                    style = TarmsButtonStyle.SUBTLE,
                    icon = Icons.Outlined.Refresh,
                    testTag = "session_refresh_artifacts_button",
                )
            },
        )
        TARMSActionRow(
            first = { mod ->
                TARMSButton(
                    label = "Generate Signed Report",
                    onClick = onGenerateReport,
                    style = TarmsButtonStyle.SECONDARY,
                    enabled = !isBusy,
                    modifier = mod,
                    testTag = "session_generate_report_button",
                )
            },
            second = { mod ->
                val latestId = reports.firstOrNull()?.runId
                TARMSButton(
                    label = "Verify Latest",
                    onClick = { latestId?.let(onVerifyReport) },
                    style = TarmsButtonStyle.SECONDARY,
                    enabled = latestId != null && !isBusy,
                    modifier = mod,
                    testTag = "session_verify_report_button",
                )
            },
        )
        reports.firstOrNull()?.let { latest ->
            KeyValueRow(key = "Latest Report", value = "${latest.runId.take(14)} (${latest.cadence})", monospaceValue = true)
            KeyValueRow(key = "SHA-256 Digest", value = latest.signedDigestHex.take(24) + "…", monospaceValue = true)
            lastReportVerified?.let { verified ->
                KeyValueRow(key = "Signature Status", value = if (verified) "VERIFIED" else "INVALID")
            }
        }
        if (timeline.isNotEmpty()) {
            TARMSSectionHeader(title = "Unified Timeline", icon = Icons.Outlined.Article)
            timeline.take(6).forEach { ev ->
                KeyValueRow(
                    key = "${ev.eventType} (${ev.actor})",
                    value = formatTimestamp(ev.timestampEpochMs),
                    monospaceValue = true,
                )
            }
        }
    }
}
