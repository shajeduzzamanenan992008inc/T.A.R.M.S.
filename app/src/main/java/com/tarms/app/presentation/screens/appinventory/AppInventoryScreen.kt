package com.tarms.app.presentation.screens.appinventory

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.presentation.components.EmptyOrErrorStateCard
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSActionRow
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSEmptyState
import com.tarms.app.presentation.components.TARMSInputField
import com.tarms.app.presentation.components.TARMSStatusIndicator
import com.tarms.app.presentation.components.TarmsButtonStyle
import com.tarms.app.presentation.theme.TarmsSpacing

@Composable
fun AppInventoryScreen(
    onNavigateBack: () -> Unit,
    viewModel: AppInventoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AppInventoryContent(
        state = state,
        onNavigateBack = onNavigateBack,
        onToggleConsent = viewModel::setConsentGranted,
        onSearchChanged = viewModel::onSearchQueryChanged,
        onToggleSystemApps = viewModel::toggleIncludeSystemApps,
        onLoadApps = viewModel::loadLocalApps,
        onSyncApps = viewModel::syncInventoryToBackend,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppInventoryContent(
    state: AppInventoryUiState,
    onNavigateBack: () -> Unit,
    onToggleConsent: (Boolean) -> Unit,
    onSearchChanged: (String) -> Unit,
    onToggleSystemApps: () -> Unit,
    onLoadApps: () -> Unit,
    onSyncApps: () -> Unit,
) {
    Scaffold(
        topBar = {
            TARMSAppTopBar(
                title = "App Inventory",
                subtitle = "CONSENTED LAUNCHER QUERY",
                onNavigateBack = onNavigateBack,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = TarmsSpacing.screenHorizontal, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(TarmsSpacing.sectionGap),
        ) {
            item {
                HeroBannerCard(
                    title = "Play-Compliant App Inventory",
                    subtitle = "Queries only launcher-visible apps (ACTION_MAIN + CATEGORY_LAUNCHER) when explicitly consented by the device owner.",
                    badgeLabel = if (state.consentGranted) "CONSENTED" else "OPT-IN REQUIRED",
                    badgeTone = if (state.consentGranted) StatusTone.SUCCESS else StatusTone.WARNING,
                    modifier = Modifier.testTag("app_inventory_hero_card"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Allow Launcher App Inventory",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = state.consentGranted,
                            onCheckedChange = onToggleConsent,
                            modifier = Modifier.testTag("app_inventory_consent_switch"),
                        )
                    }
                }
            }

            item {
                TARMSActionRow(
                    first = { mod ->
                        TARMSButton(
                            label = if (state.isLoading) "Loading…" else "Scan Launchers",
                            onClick = onLoadApps,
                            enabled = state.consentGranted && !state.isLoading,
                            isLoading = state.isLoading,
                            icon = Icons.Outlined.Refresh,
                            modifier = mod,
                            testTag = "app_inventory_load_button",
                        )
                    },
                    second = { mod ->
                        TARMSButton(
                            label = if (state.isSyncing) "Syncing…" else "Sync Backend",
                            onClick = onSyncApps,
                            style = TarmsButtonStyle.SECONDARY,
                            enabled = state.consentGranted && state.apps.isNotEmpty() && !state.isSyncing,
                            isLoading = state.isSyncing,
                            icon = Icons.Outlined.CloudUpload,
                            modifier = mod,
                            testTag = "app_inventory_sync_button",
                        )
                    },
                )
            }

            item {
                TARMSCard {
                    TARMSInputField(
                        value = state.searchQuery,
                        onValueChange = onSearchChanged,
                        label = "Filter Applications",
                        placeholder = "Package or app name",
                        leadingIcon = Icons.Outlined.Search,
                        modifier = Modifier.testTag("app_inventory_search_input"),
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = state.includeSystemApps,
                            onClick = onToggleSystemApps,
                            label = { Text("Include System Launchers") },
                            modifier = Modifier.testTag("app_inventory_system_chip"),
                        )
                    }
                }
            }

            state.feedbackMessage?.let { msg ->
                item {
                    EmptyOrErrorStateCard(
                        title = if (state.isErrorFeedback) "Inventory Notice" else "Inventory Updated",
                        description = msg,
                        isError = state.isErrorFeedback,
                        modifier = Modifier.testTag("app_inventory_feedback_card"),
                    )
                }
            }

            val itemsList = state.filteredApps
            if (itemsList.isEmpty()) {
                item {
                    TARMSEmptyState(
                        icon = Icons.Outlined.Apps,
                        title = if (state.consentGranted) "No Apps Loaded" else "Consent Required",
                        description = if (state.consentGranted) {
                            "Tap Scan Launchers to inspect launcher-visible packages on this device."
                        } else {
                            "Enable Allow Launcher App Inventory above to query launcher activities."
                        },
                    )
                }
            } else {
                items(itemsList, key = { it.packageName }) { app ->
                    TARMSCard(modifier = Modifier.testTag("app_inventory_item_${app.packageName}")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = app.appName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TARMSStatusIndicator(
                                label = if (app.isSystemApp) "SYSTEM" else "USER",
                                tone = if (app.isSystemApp) StatusTone.NEUTRAL else StatusTone.INFO,
                            )
                        }
                        KeyValueRow(
                            key = "Version",
                            value = "${app.versionName} (${app.versionCode})",
                            monospaceValue = true,
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
