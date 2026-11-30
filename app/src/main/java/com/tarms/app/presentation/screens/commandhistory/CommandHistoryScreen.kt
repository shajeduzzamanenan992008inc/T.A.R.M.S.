package com.tarms.app.presentation.screens.commandhistory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.R
import com.tarms.app.domain.model.RemoteCommandItem
import com.tarms.app.presentation.components.EmptyOrErrorStateCard
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSEmptyState
import com.tarms.app.presentation.components.TARMSIconButton
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TARMSStatusIndicator
import com.tarms.app.presentation.components.TarmsButtonStyle
import com.tarms.app.presentation.components.formatTimestamp
import com.tarms.app.presentation.theme.TarmsSpacing

private val COMMAND_TYPE_FILTERS = listOf(
    "REFRESH_TELEMETRY",
    "RUN_NETWORK_DIAGNOSTICS",
    "SYNC_APP_INVENTORY",
    "GENERATE_SIGNED_REPORT",
    "START_SUPPORT_SESSION",
    "STOP_SUPPORT_SESSION",
    "REQUEST_GUIDED_SCREEN_SHARE",
    "REVOKE_SESSION",
)

private val STATUS_FILTERS = listOf(
    "PENDING",
    "AUTHORIZED",
    "DELIVERED",
    "AWAITING_DEVICE_APPROVAL",
    "EXECUTING",
    "COMPLETED",
    "FAILED",
    "REJECTED",
    "EXPIRED",
    "CANCELLED",
)

@Composable
fun CommandHistoryScreen(
    onNavigateBack: () -> Unit,
    viewModel: CommandHistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Sensitive, server-derived command metadata must not survive leaving the screen.
    DisposableEffect(Unit) {
        onDispose { viewModel.clearSensitiveState() }
    }

    CommandHistoryContent(
        state = state,
        onNavigateBack = onNavigateBack,
        onRefresh = viewModel::refresh,
        onLoadMore = viewModel::loadMore,
        onCommandTypeFilterChange = viewModel::onCommandTypeFilterChange,
        onStatusFilterChange = viewModel::onStatusFilterChange,
        onRangeChange = viewModel::onRangeChange,
        onClearFilters = viewModel::clearFilters,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommandHistoryContent(
    state: CommandHistoryUiState,
    onNavigateBack: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onCommandTypeFilterChange: (String) -> Unit,
    onStatusFilterChange: (String) -> Unit,
    onRangeChange: (CommandHistoryRange) -> Unit,
    onClearFilters: () -> Unit,
) {
    Scaffold(
        topBar = {
            TARMSAppTopBar(
                title = "Command History",
                subtitle = "OWNER-SCOPED · SERVER-FILTERED · REDACTED",
                onNavigateBack = onNavigateBack,
                actions = {
                    TARMSIconButton(
                        icon = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh),
                        onClick = onRefresh,
                        modifier = Modifier.testTag("command_history_refresh"),
                    )
                },
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = TarmsSpacing.screenHorizontal, vertical = 16.dp)
                .testTag("command_history_screen"),
            verticalArrangement = Arrangement.spacedBy(TarmsSpacing.sectionGap),
        ) {
            HeroBannerCard(
                title = "Audited Command Trail",
                subtitle = if (state.total > 0) {
                    "${state.commands.size} of ${state.total} commands loaded. Raw device results are never requested or shown."
                } else {
                    "Every allowlisted remote command appears here with its authorization and execution outcome."
                },
                badgeLabel = if (state.total > 0) "${state.total} TOTAL" else "NO DATA YET",
                badgeTone = if (state.errorMessage != null) StatusTone.WARNING else StatusTone.INFO,
                modifier = Modifier.testTag("command_history_hero"),
            )

            TARMSCard {
                TARMSSectionHeader(
                    title = "Filters",
                    subtitle = "Applied on the server",
                    icon = Icons.Outlined.History,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = state.commandTypeFilter.isBlank(),
                        onClick = { onCommandTypeFilterChange("") },
                        label = { Text("All types") },
                        modifier = Modifier.testTag("command_history_type_all"),
                    )
                    COMMAND_TYPE_FILTERS.forEach { type ->
                        FilterChip(
                            selected = state.commandTypeFilter == type,
                            onClick = { onCommandTypeFilterChange(if (state.commandTypeFilter == type) "" else type) },
                            label = { Text(type) },
                            modifier = Modifier.testTag("command_history_type_${type.lowercase()}"),
                        )
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = state.statusFilter.isBlank(),
                        onClick = { onStatusFilterChange("") },
                        label = { Text("All statuses") },
                        modifier = Modifier.testTag("command_history_status_all"),
                    )
                    STATUS_FILTERS.forEach { status ->
                        FilterChip(
                            selected = state.statusFilter == status,
                            onClick = { onStatusFilterChange(if (state.statusFilter == status) "" else status) },
                            label = { Text(status) },
                            modifier = Modifier.testTag("command_history_status_${status.lowercase()}"),
                        )
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CommandHistoryRange.entries.forEach { range ->
                        FilterChip(
                            selected = state.range == range,
                            onClick = { onRangeChange(range) },
                            label = { Text(range.label) },
                            modifier = Modifier.testTag("command_history_range_${range.name.lowercase()}"),
                        )
                    }
                }
                if (state.isFiltered) {
                    TARMSButton(
                        label = "Clear filters",
                        onClick = onClearFilters,
                        style = TarmsButtonStyle.SECONDARY,
                        testTag = "command_history_clear_filters",
                    )
                }
            }

            when {
                state.isLoading && state.commands.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.testTag("command_history_loading"))
                    }
                }

                state.errorMessage != null && state.commands.isEmpty() -> {
                    EmptyOrErrorStateCard(
                        icon = Icons.Outlined.History,
                        title = "Command history unavailable",
                        description = state.errorMessage,
                        isError = true,
                        actionLabel = "Retry",
                        onAction = onRefresh,
                        modifier = Modifier.testTag("command_history_error"),
                    )
                }

                state.commands.isEmpty() -> {
                    TARMSEmptyState(
                        icon = Icons.Outlined.History,
                        title = if (state.isFiltered) "No Commands Match" else "No Commands Yet",
                        description = if (state.isFiltered) {
                            "No command matches the selected type, status or time range."
                        } else {
                            "Allowlisted commands issued from this device or Telegram appear here."
                        },
                        actionLabel = if (state.isFiltered) "Clear filters" else "Refresh",
                        onAction = if (state.isFiltered) onClearFilters else onRefresh,
                        modifier = Modifier.testTag("command_history_empty"),
                    )
                }

                else -> {
                    TARMSSectionHeader(
                        title = "Commands",
                        subtitle = "${state.commands.size} loaded",
                        icon = Icons.Outlined.History,
                    )
                    // A failed page load must not hide rows that already loaded.
                    state.errorMessage?.let { message ->
                        EmptyOrErrorStateCard(
                            title = "Could not load more commands",
                            description = message,
                            isError = true,
                            actionLabel = "Retry",
                            onAction = onRefresh,
                            modifier = Modifier.testTag("command_history_inline_error"),
                        )
                    }
                    state.commands.forEach { command ->
                        CommandHistoryCard(command)
                    }
                    if (state.hasMore) {
                        TARMSButton(
                            label = if (state.isLoadingMore) "Loading…" else "Load more",
                            onClick = onLoadMore,
                            style = TarmsButtonStyle.SECONDARY,
                            enabled = !state.isLoadingMore,
                            isLoading = state.isLoadingMore,
                            testTag = "command_history_load_more",
                        )
                    } else {
                        Text(
                            text = "End of history · ${state.total} command(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .semantics { contentDescription = "End of command history" },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommandHistoryCard(command: RemoteCommandItem) {
    val isExpired = command.expired || command.status == "EXPIRED"
    val tone = when {
        isExpired -> StatusTone.WARNING
        command.status == "COMPLETED" -> StatusTone.SUCCESS
        command.status in setOf("FAILED", "REJECTED", "CANCELLED") -> StatusTone.ERROR
        command.status == "PENDING" || command.status == "AWAITING_DEVICE_APPROVAL" -> StatusTone.WARNING
        else -> StatusTone.INFO
    }
    TARMSCard(
        highlighted = isExpired,
        modifier = Modifier.testTag("command_history_card_${command.commandId}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = command.commandType, style = MaterialTheme.typography.titleSmall)
            TARMSStatusIndicator(
                label = if (isExpired) "EXPIRED" else command.status,
                tone = tone,
            )
        }
        KeyValueRow(key = "Device", value = command.deviceId.take(14))
        KeyValueRow(key = "Created", value = formatTimestamp(command.createdAtEpochMs))
        KeyValueRow(
            key = "Completed",
            value = command.completedAtEpochMs?.let { formatTimestamp(it) } ?: "Not completed",
        )
        if (command.resultSummary.isNotBlank()) {
            KeyValueRow(key = "Summary", value = command.resultSummary)
        }
        if (command.errorCode.isNotBlank()) {
            KeyValueRow(key = "Error", value = command.errorCode, monospaceValue = true)
        }
    }
}
