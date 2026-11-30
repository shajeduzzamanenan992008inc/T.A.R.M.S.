package com.tarms.app.presentation.screens.networkdiag

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.presentation.components.EmptyOrErrorStateCard
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSInputField
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.formatTimestamp
import com.tarms.app.presentation.theme.TarmsSpacing

@Composable
fun NetworkDiagnosticsScreen(
    onNavigateBack: () -> Unit,
    viewModel: NetworkDiagnosticsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    NetworkDiagnosticsContent(
        state = state,
        onNavigateBack = onNavigateBack,
        onHostnameChanged = viewModel::onHostnameChanged,
        onRunDiagnostics = viewModel::runDiagnostics,
    )
}

@Composable
fun NetworkDiagnosticsContent(
    state: NetworkDiagnosticsUiState,
    onNavigateBack: () -> Unit,
    onHostnameChanged: (String) -> Unit,
    onRunDiagnostics: () -> Unit,
) {
    val latest = state.latestResult
    val tone = when {
        latest == null -> StatusTone.NEUTRAL
        latest.isValidated && latest.dnsResolved -> StatusTone.SUCCESS
        latest.dnsResolved || latest.httpStatusCode in 200..299 -> StatusTone.INFO
        else -> StatusTone.WARNING
    }

    Scaffold(
        topBar = {
            TARMSAppTopBar(
                title = "Network Diagnostics",
                subtitle = "CONNECTIVITY · DNS · HTTPS",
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
                title = "Genuine Network Probe",
                subtitle = "Measures active ConnectivityManager transport flags, real InetAddress DNS resolution latency, and HTTPS /v1/health response time.",
                badgeLabel = latest?.transport ?: "READY",
                badgeTone = tone,
                modifier = Modifier.testTag("netdiag_hero_card"),
            )

            TARMSCard {
                TARMSSectionHeader(
                    title = "Probe Configuration",
                    icon = Icons.Outlined.Dns,
                )
                TARMSInputField(
                    value = state.dnsHostnameInput,
                    onValueChange = onHostnameChanged,
                    label = "DNS Probe Hostname",
                    placeholder = "api.telegram.org",
                    modifier = Modifier.testTag("netdiag_hostname_input"),
                )
                TARMSButton(
                    label = if (state.isRunning) "Probing Network…" else "Run Network Diagnostics",
                    onClick = onRunDiagnostics,
                    enabled = !state.isRunning,
                    isLoading = state.isRunning,
                    icon = Icons.Outlined.PlayArrow,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "netdiag_run_button",
                )
            }

            if (latest != null) {
                TARMSCard(
                    highlighted = true,
                    modifier = Modifier.testTag("netdiag_latest_card"),
                ) {
                    TARMSSectionHeader(
                        title = "Latest Probe Result",
                        icon = Icons.Outlined.NetworkCheck,
                    )
                    KeyValueRow(key = "Transport", value = latest.transport, monospaceValue = true)
                    KeyValueRow(key = "Validated", value = if (latest.isValidated) "Yes" else "No")
                    KeyValueRow(key = "Metered", value = if (latest.isMetered) "Yes" else "No")
                    KeyValueRow(
                        key = "DNS (${latest.dnsHostname})",
                        value = if (latest.dnsResolved) "Resolved (${latest.dnsLatencyMs} ms)" else "Failed (${latest.dnsLatencyMs} ms)",
                        monospaceValue = true,
                    )
                    KeyValueRow(
                        key = "HTTPS Endpoint",
                        value = latest.httpEndpoint.ifBlank { "Backend Not Configured" },
                        monospaceValue = true,
                    )
                    KeyValueRow(
                        key = "HTTPS Result",
                        value = if (latest.httpStatusCode > 0) "HTTP ${latest.httpStatusCode} (${latest.httpLatencyMs} ms)" else "Skipped / Unreachable",
                        monospaceValue = true,
                    )
                    KeyValueRow(key = "Captured", value = formatTimestamp(latest.capturedAtEpochMs))
                }
            }

            state.feedbackMessage?.let { msg ->
                EmptyOrErrorStateCard(
                    title = if (state.isErrorFeedback) "Diagnostic Error" else "Diagnostic Complete",
                    description = msg,
                    isError = state.isErrorFeedback,
                    modifier = Modifier.testTag("netdiag_feedback_card"),
                )
            }

            if (state.history.isNotEmpty()) {
                TARMSCard {
                    TARMSSectionHeader(
                        title = "Backend Diagnostic History",
                        icon = Icons.Outlined.History,
                    )
                    state.history.take(8).forEach { entry ->
                        KeyValueRow(
                            key = "${entry.transport} · ${entry.dnsHostname}",
                            value = "DNS ${entry.dnsLatencyMs}ms · HTTP ${entry.httpStatusCode} (${entry.httpLatencyMs}ms)",
                            monospaceValue = true,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
