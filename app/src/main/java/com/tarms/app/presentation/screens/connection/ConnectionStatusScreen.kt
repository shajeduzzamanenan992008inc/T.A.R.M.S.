package com.tarms.app.presentation.screens.connection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Http
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.R
import com.tarms.app.domain.model.ConnectionState
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.presentation.animation.TarmsArchitectureFlowVisual
import com.tarms.app.presentation.animation.TarmsTelegramBridgeVisual
import com.tarms.app.presentation.animation.tarmsStaggeredEntrance
import com.tarms.app.presentation.components.EmptyOrErrorStateCard
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSActionRow
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSGlassPanel
import com.tarms.app.presentation.components.TARMSInputField
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TarmsButtonStyle
import com.tarms.app.presentation.components.formatTimestamp
import com.tarms.app.presentation.theme.TarmsSpacing

@Composable
fun ConnectionStatusScreen(
    onNavigateBack: () -> Unit,
    viewModel: ConnectionViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ConnectionStatusContent(
        state = state,
        onNavigateBack = onNavigateBack,
        onEndpointChanged = viewModel::onEndpointChanged,
        onSaveEndpoint = viewModel::saveEndpoint,
        onCheckHealth = viewModel::checkHealth,
    )
}

@Composable
fun ConnectionStatusContent(
    state: ConnectionUiState,
    onNavigateBack: () -> Unit,
    onEndpointChanged: (String) -> Unit,
    onSaveEndpoint: () -> Unit,
    onCheckHealth: () -> Unit,
) {
    val snap = state.snapshot

    val telegramSummary = when (val tg = state.telegramStatus) {
        is TelegramConnectionStatus.Connected -> "@${tg.botUsername} · ${tg.mode.label}"
        TelegramConnectionStatus.Connecting -> "Verifying Bot Connection…"
        is TelegramConnectionStatus.Failed -> "Verification Failed (${tg.code})"
        is TelegramConnectionStatus.Disconnected -> "Disconnected (Setup Required)"
    }

    val (badgeLabel, badgeTone, summaryText) = when (val conn = snap.connectionState) {
        ConnectionState.NotConfigured -> Triple(
            "NOT CONFIGURED",
            StatusTone.NEUTRAL,
            "No custom HTTPS proxy endpoint configured. Telegram verification uses encrypted direct HTTPS unless you enter an https:// proxy.",
        )
        ConnectionState.Connecting -> Triple(
            "CHECKING TLS",
            StatusTone.INFO,
            "Verifying HTTPS reachability and protocol health…",
        )
        is ConnectionState.Connected -> Triple(
            "CONNECTED",
            StatusTone.SUCCESS,
            "Authenticated TLS endpoint ${conn.endpointHost} responded in ${conn.latencyMs}ms.",
        )
        ConnectionState.Disconnected -> Triple(
            "DISCONNECTED",
            StatusTone.WARNING,
            "Configured HTTPS backend could not be reached.",
        )
        is ConnectionState.AuthError -> Triple(
            "AUTH ERROR",
            StatusTone.ERROR,
            conn.reason,
        )
        ConnectionState.NetworkUnavailable -> Triple(
            "OFFLINE",
            StatusTone.WARNING,
            "Device reports no active Wi-Fi or cellular network transport.",
        )
    }

    val focusManager = LocalFocusManager.current

    Scaffold(
        topBar = {
            TARMSAppTopBar(
                title = "Connection Status",
                subtitle = "HTTPS-ONLY TRANSPORT",
                onNavigateBack = onNavigateBack,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = TarmsSpacing.screenHorizontal, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(TarmsSpacing.sectionGap),
        ) {
            HeroBannerCard(
                title = "Backend & Transport Health",
                subtitle = summaryText,
                badgeLabel = badgeLabel,
                badgeTone = badgeTone,
                modifier = Modifier.tarmsStaggeredEntrance(0),
            ) {
                TarmsTelegramBridgeVisual(
                    isConnected = snap.connectionState is ConnectionState.Connected ||
                        state.telegramStatus is TelegramConnectionStatus.Connected,
                    isConnecting = snap.connectionState == ConnectionState.Connecting || state.isBusy,
                )
            }

            TARMSCard(modifier = Modifier.tarmsStaggeredEntrance(1)) {
                TARMSSectionHeader(
                    title = "Transport Telemetry",
                    iconPainter = painterResource(
                        id = if (snap.connectionState is ConnectionState.Connected) {
                            R.drawable.ic_tarms_radar_node
                        } else {
                            R.drawable.ic_tarms_pulse_wave
                        },
                    ),
                )
                TarmsArchitectureFlowVisual(
                    backendConfigured = snap.backendBaseUrl.isNotBlank(),
                    telegramConnected = state.telegramStatus is TelegramConnectionStatus.Connected,
                    sessionActive = snap.connectionState is ConnectionState.Connected,
                )
                KeyValueRow(key = "Active Network", value = snap.networkTransport.label)
                KeyValueRow(key = "Telegram Bot", value = telegramSummary)
                KeyValueRow(
                    key = "Configured Proxy",
                    value = snap.backendBaseUrl.ifBlank { "None (Direct Encrypted HTTPS)" },
                    monospaceValue = true,
                )
                KeyValueRow(
                    key = "Last Health Check",
                    value = formatTimestamp(snap.lastCheckedEpochMs),
                    monospaceValue = true,
                )
            }

            TARMSGlassPanel(modifier = Modifier.tarmsStaggeredEntrance(2)) {
                TARMSSectionHeader(
                    title = "HTTPS Backend Proxy (Optional)",
                    icon = Icons.Outlined.CloudSync,
                )
                Text(
                    text = "Only https:// URLs are accepted. Cleartext HTTP, embedded credentials, and raw bot tokens in the URL field are rejected automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TARMSInputField(
                    value = state.endpointInput,
                    onValueChange = onEndpointChanged,
                    label = "HTTPS Backend Base URL",
                    placeholder = "https://api.your-tarms-server.example",
                    isError = state.isErrorFeedback,
                    leadingIcon = Icons.Outlined.Http,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            if (!state.isBusy) {
                                onSaveEndpoint()
                            }
                        },
                    ),
                    modifier = Modifier.testTag("connection_endpoint_input"),
                )
                TARMSActionRow(
                    first = { mod ->
                        TARMSButton(
                            label = "Save Endpoint",
                            onClick = onSaveEndpoint,
                            enabled = !state.isBusy,
                            modifier = mod,
                            testTag = "connection_save_button",
                        )
                    },
                    second = { mod ->
                        TARMSButton(
                            label = if (state.isBusy) "Checking…" else "Check Health",
                            onClick = onCheckHealth,
                            style = TarmsButtonStyle.SECONDARY,
                            enabled = !state.isBusy,
                            isLoading = state.isBusy,
                            modifier = mod,
                            testTag = "connection_check_health_button",
                        )
                    },
                )
            }

            state.feedbackMessage?.let { msg ->
                EmptyOrErrorStateCard(
                    title = if (state.isErrorFeedback) "Connection Notice" else "Connection Update",
                    description = msg,
                    isError = state.isErrorFeedback,
                    modifier = Modifier.testTag("connection_feedback_card"),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
