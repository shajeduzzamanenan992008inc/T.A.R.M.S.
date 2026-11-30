package com.tarms.app.presentation.screens.logs

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.R
import com.tarms.app.domain.model.AuditCategory
import com.tarms.app.domain.model.AuditLogEntry
import com.tarms.app.domain.model.AuditSeverity
import com.tarms.app.presentation.animation.TarmsPulseDivider
import com.tarms.app.presentation.animation.tarmsStaggeredEntrance
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSEmptyState
import com.tarms.app.presentation.components.TARMSIconButton
import com.tarms.app.presentation.components.TARMSStatusIndicator
import com.tarms.app.presentation.components.accentColor
import com.tarms.app.presentation.components.formatTimestamp
import com.tarms.app.presentation.theme.JetBrainsMonoFamily
import com.tarms.app.presentation.theme.TarmsSpacing

@Composable
fun AuditLogsScreen(
    onNavigateBack: () -> Unit,
    viewModel: AuditLogsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AuditLogsContent(
        state = state,
        onNavigateBack = onNavigateBack,
        onSelectCategory = viewModel::selectCategory,
        onClearNonSecurityLogs = viewModel::clearNonSecurityLogs,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuditLogsContent(
    state: AuditLogsUiState,
    onNavigateBack: () -> Unit,
    onSelectCategory: (AuditCategory?) -> Unit,
    onClearNonSecurityLogs: () -> Unit,
) {
    Scaffold(
        topBar = {
            TARMSAppTopBar(
                title = "Security & Activity Logs",
                subtitle = "LOCAL AUDIT TRAIL",
                onNavigateBack = onNavigateBack,
                actions = {
                    TARMSIconButton(
                        icon = Icons.Outlined.DeleteSweep,
                        contentDescription = "Clear informational logs",
                        onClick = onClearNonSecurityLogs,
                        modifier = Modifier.testTag("logs_clear_button"),
                    )
                },
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            val alertCount = state.visibleEntries.count { it.severity == AuditSeverity.SECURITY_ALERT }
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TarmsSpacing.screenHorizontal, vertical = 8.dp)
                    .testTag("logs_summary_banner"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_tarms_shield_check),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "${state.visibleEntries.size} shown · ${state.allEntriesCount} total",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                TARMSStatusIndicator(
                    label = if (alertCount > 0) "$alertCount ALERTS" else "CLEAN TRAIL",
                    tone = if (alertCount > 0) StatusTone.ERROR else StatusTone.SUCCESS,
                    pulse = alertCount > 0,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = TarmsSpacing.screenHorizontal, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = state.selectedCategory == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text("All (${state.allEntriesCount})") },
                    modifier = Modifier.testTag("logs_filter_all"),
                )
                AuditCategory.entries.forEach { category ->
                    FilterChip(
                        selected = state.selectedCategory == category,
                        onClick = { onSelectCategory(category) },
                        label = { Text(category.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        modifier = Modifier.testTag("logs_filter_${category.name.lowercase()}"),
                    )
                }
            }

            TarmsPulseDivider()

            if (state.visibleEntries.isEmpty()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    TARMSEmptyState(
                        icon = Icons.Outlined.History,
                        title = "No Matching Audit Entries",
                        description = if (state.selectedCategory == null) {
                            "Security, consent, pairing, and connection events are recorded here automatically."
                        } else {
                            "No events recorded yet in the ${state.selectedCategory?.name} category."
                        },
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(state.visibleEntries, key = { _, item -> item.id }) { idx, entry ->
                        AuditLogCard(
                            entry = entry,
                            modifier = Modifier.tarmsStaggeredEntrance(idx),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuditLogCard(
    entry: AuditLogEntry,
    modifier: Modifier = Modifier,
) {
    val (severityLabel, tone) = when (entry.severity) {
        AuditSeverity.INFO -> "INFO" to StatusTone.INFO
        AuditSeverity.WARNING -> "WARNING" to StatusTone.WARNING
        AuditSeverity.SECURITY_ALERT -> "SECURITY ALERT" to StatusTone.ERROR
    }

    TARMSCard(
        highlighted = entry.severity == AuditSeverity.SECURITY_ALERT,
        accentColor = tone.accentColor(),
        modifier = modifier,
    ) {
        val categoryIconRes = when (entry.category) {
            AuditCategory.CONSENT -> R.drawable.ic_tarms_shield_check
            AuditCategory.PAIRING, AuditCategory.SESSION -> R.drawable.ic_tarms_radar_node
            AuditCategory.CONNECTION -> R.drawable.ic_tarms_pulse_wave
            else -> R.drawable.ic_tarms_terminal
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(end = 8.dp),
            ) {
                Icon(
                    painter = painterResource(id = categoryIconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = entry.category.name,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            TARMSStatusIndicator(
                label = severityLabel,
                tone = tone,
                pulse = entry.severity == AuditSeverity.SECURITY_ALERT,
            )
        }
        Text(
            text = entry.title,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = entry.detail,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = formatTimestamp(entry.timestampEpochMs),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
