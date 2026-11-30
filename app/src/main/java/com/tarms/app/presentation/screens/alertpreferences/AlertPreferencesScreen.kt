package com.tarms.app.presentation.screens.alertpreferences

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import com.tarms.app.domain.model.AlertPreferenceItem
import com.tarms.app.presentation.components.EmptyOrErrorStateCard
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSEmptyState
import com.tarms.app.presentation.components.TARMSIconButton
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TARMSStatusIndicator
import com.tarms.app.presentation.theme.TarmsSpacing

@Composable
fun AlertPreferencesScreen(
    onNavigateBack: () -> Unit,
    viewModel: AlertPreferencesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        onDispose { viewModel.clearSensitiveState() }
    }

    AlertPreferencesContent(
        state = state,
        onNavigateBack = onNavigateBack,
        onRefresh = viewModel::refresh,
        onToggle = viewModel::setEnabled,
    )
}

@Composable
fun AlertPreferencesContent(
    state: AlertPreferencesUiState,
    onNavigateBack: () -> Unit,
    onRefresh: () -> Unit,
    onToggle: (String, Boolean) -> Unit,
) {
    Scaffold(
        topBar = {
            TARMSAppTopBar(
                title = "Alert Preferences",
                subtitle = "PER-DEVICE TELEGRAM ALERTS · OWNER CONTROLLED",
                onNavigateBack = onNavigateBack,
                actions = {
                    TARMSIconButton(
                        icon = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh),
                        onClick = onRefresh,
                        modifier = Modifier.testTag("alert_prefs_refresh"),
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
                .testTag("alert_prefs_screen"),
            verticalArrangement = Arrangement.spacedBy(TarmsSpacing.sectionGap),
        ) {
            HeroBannerCard(
                title = "Notification Controls",
                subtitle = "Disabled alerts are suppressed on the backend, not only hidden in this app. Security alerts such as session revocation are never suppressed by maintenance windows.",
                badgeLabel = if (state.savingAlertType != null) "SAVING" else "SYNCED",
                badgeTone = if (state.savingAlertType != null) StatusTone.WARNING else StatusTone.SUCCESS,
                modifier = Modifier.testTag("alert_prefs_hero"),
            )

            state.successMessage?.let { message ->
                EmptyOrErrorStateCard(
                    title = "Preference Saved",
                    description = message,
                    isError = false,
                    modifier = Modifier.testTag("alert_prefs_success"),
                )
            }

            when {
                state.isLoading && state.items.isEmpty() -> {
                    TARMSCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.testTag("alert_prefs_loading"),
                            )
                            Text(
                                text = "Loading alert preferences…",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }

                state.errorMessage != null && state.items.isEmpty() -> {
                    EmptyOrErrorStateCard(
                        icon = Icons.Outlined.NotificationsActive,
                        title = "Preferences unavailable",
                        description = state.errorMessage,
                        isError = true,
                        actionLabel = "Retry",
                        onAction = onRefresh,
                        modifier = Modifier.testTag("alert_prefs_error"),
                    )
                }

                state.items.isEmpty() -> {
                    TARMSEmptyState(
                        icon = Icons.Outlined.NotificationsActive,
                        title = "No Alert Types",
                        description = "The backend reported no implemented alert types for this account.",
                        actionLabel = "Refresh",
                        onAction = onRefresh,
                        modifier = Modifier.testTag("alert_prefs_empty"),
                    )
                }

                else -> {
                    TARMSSectionHeader(
                        title = "Alert Types",
                        subtitle = "${state.items.count { it.enabled }} of ${state.items.size} enabled",
                        icon = Icons.Outlined.NotificationsActive,
                    )
                    state.items.forEach { item ->
                        AlertPreferenceCard(
                            item = item,
                            isSaving = state.savingAlertType == item.alertType,
                            onToggle = { enabled -> onToggle(item.alertType, enabled) },
                        )
                    }
                    state.errorMessage?.let { message ->
                        EmptyOrErrorStateCard(
                            title = "Save Failed",
                            description = message,
                            isError = true,
                            actionLabel = "Retry",
                            onAction = onRefresh,
                            modifier = Modifier.testTag("alert_prefs_save_error"),
                        )
                    }
                }
            }

            TARMSCard {
                TARMSSectionHeader(title = "Not offered here", icon = Icons.Outlined.NotificationsActive)
                Text(
                    text = "Only alerts the backend actually emits are listed. \"Pairing requested\" and \"Session expired\" have no backend event, so they are intentionally absent.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AlertPreferenceCard(
    item: AlertPreferenceItem,
    isSaving: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    TARMSCard(highlighted = item.enabled) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = item.alertType,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = item.enabled,
                onCheckedChange = { onToggle(it) },
                enabled = !isSaving,
                modifier = Modifier
                    .testTag("alert_pref_switch_${item.alertType.lowercase()}")
                    .semantics {
                        contentDescription = "${item.title} alerts " + if (item.enabled) "enabled" else "disabled"
                    },
            )
        }
        Text(
            text = item.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (isSaving) {
            TARMSStatusIndicator(label = "SAVING", tone = StatusTone.WARNING)
        }
        if (item.alertType == "LOW_BATTERY") {
            Text(
                text = "Threshold ${item.batteryThresholdPct}% · managed from Settings",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (item.alertType == "DEVICE_OFFLINE") {
            Text(
                text = "Grace window ${item.offlineGraceMs / 1000}s · managed from Settings",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
