package com.tarms.app.presentation.screens.fleet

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DevicesOther
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.R
import com.tarms.app.presentation.components.EmptyOrErrorStateCard
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSActionRow
import com.tarms.app.presentation.components.TARMSAnimatedDialog
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSDeviceCard
import com.tarms.app.presentation.components.TARMSEmptyState
import com.tarms.app.presentation.components.TARMSIconButton
import com.tarms.app.presentation.components.TARMSInputField
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TarmsButtonStyle
import com.tarms.app.presentation.components.formatTimestamp
import com.tarms.app.presentation.theme.TarmsSpacing

@Composable
fun FleetDashboardScreen(
    onNavigateBack: () -> Unit,
    viewModel: FleetDashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    FleetDashboardContent(
        state = state,
        onNavigateBack = onNavigateBack,
        onSearchChanged = viewModel::onSearchQueryChanged,
        onSearchSubmit = viewModel::refreshDevices,
        onSelectGroup = viewModel::selectGroupFilter,
        onSelectStatus = viewModel::selectStatusFilter,
        onRefreshAll = viewModel::refreshAll,
        onCreateGroup = viewModel::createGroup,
        onAssignDeviceToGroup = viewModel::assignDeviceToGroup,
        onUpdateDeviceTags = viewModel::updateDeviceTags,
        onCreatePolicy = viewModel::createPolicy,
        onAssignPolicy = viewModel::assignPolicyToDevice,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FleetDashboardContent(
    state: FleetDashboardUiState,
    onNavigateBack: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onSelectGroup: (String) -> Unit,
    onSelectStatus: (String) -> Unit,
    onRefreshAll: () -> Unit,
    onCreateGroup: (String, String) -> Unit,
    onAssignDeviceToGroup: (String, String) -> Unit,
    onUpdateDeviceTags: (String, String) -> Unit,
    onCreatePolicy: (String, Boolean, Boolean, Int, Int) -> Unit,
    onAssignPolicy: (String, String) -> Unit,
) {
    var showCreateGroupDialog by rememberSaveable { mutableStateOf(false) }
    var showCreatePolicyDialog by rememberSaveable { mutableStateOf(false) }
    var editingTagsDeviceId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingTagsText by rememberSaveable { mutableStateOf("") }

    if (showCreateGroupDialog) {
        var groupName by rememberSaveable { mutableStateOf("") }
        var groupDesc by rememberSaveable { mutableStateOf("") }
        TARMSAnimatedDialog(
            onDismissRequest = { showCreateGroupDialog = false },
            title = "Create Fleet Group",
            icon = Icons.Outlined.FolderCopy,
            body = {
                TARMSInputField(value = groupName, onValueChange = { groupName = it }, label = "Group Name", placeholder = "Field Operations")
                TARMSInputField(value = groupDesc, onValueChange = { groupDesc = it }, label = "Description", placeholder = "Assigned support fleet")
            },
            confirmButton = {
                TARMSButton(
                    label = "Create",
                    onClick = {
                        showCreateGroupDialog = false
                        onCreateGroup(groupName, groupDesc)
                    },
                    enabled = groupName.isNotBlank(),
                    testTag = "fleet_confirm_create_group_button",
                )
            },
            dismissButton = { TextButton(onClick = { showCreateGroupDialog = false }) { Text("Cancel") } },
        )
    }

    if (showCreatePolicyDialog) {
        var policyName by rememberSaveable { mutableStateOf("") }
        var reqBiometric by rememberSaveable { mutableStateOf(true) }
        var reqTotp by rememberSaveable { mutableStateOf(false) }
        TARMSAnimatedDialog(
            onDismissRequest = { showCreatePolicyDialog = false },
            title = "Create Policy Profile",
            icon = Icons.Outlined.Policy,
            body = {
                TARMSInputField(value = policyName, onValueChange = { policyName = it }, label = "Policy Name", placeholder = "Strict Support Policy")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = reqBiometric, onCheckedChange = { reqBiometric = it })
                    Text("Require Biometric Confirmation", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = reqTotp, onCheckedChange = { reqTotp = it })
                    Text("Require Owner 2FA (TOTP)", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TARMSButton(
                    label = "Create Policy",
                    onClick = {
                        showCreatePolicyDialog = false
                        onCreatePolicy(policyName, reqBiometric, reqTotp, 30, 20)
                    },
                    enabled = policyName.isNotBlank(),
                    testTag = "fleet_confirm_create_policy_button",
                )
            },
            dismissButton = { TextButton(onClick = { showCreatePolicyDialog = false }) { Text("Cancel") } },
        )
    }

    editingTagsDeviceId?.let { targetDevId ->
        TARMSAnimatedDialog(
            onDismissRequest = { editingTagsDeviceId = null },
            title = "Edit Device Tags",
            body = {
                TARMSInputField(
                    value = editingTagsText,
                    onValueChange = { editingTagsText = it },
                    label = "Comma-separated Tags",
                    placeholder = "prod, support, kiosk",
                )
            },
            confirmButton = {
                TARMSButton(
                    label = "Save Tags",
                    onClick = {
                        editingTagsDeviceId = null
                        onUpdateDeviceTags(targetDevId, editingTagsText)
                    },
                )
            },
            dismissButton = { TextButton(onClick = { editingTagsDeviceId = null }) { Text("Cancel") } },
        )
    }

    Scaffold(
        topBar = {
            TARMSAppTopBar(
                title = "Fleet & Policies",
                subtitle = "MULTI-DEVICE GOVERNANCE",
                onNavigateBack = onNavigateBack,
                actions = {
                    TARMSIconButton(
                        icon = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh),
                        onClick = onRefreshAll,
                        modifier = Modifier.testTag("fleet_refresh_button"),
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
                .padding(horizontal = TarmsSpacing.screenHorizontal, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(TarmsSpacing.sectionGap),
        ) {
            HeroBannerCard(
                title = "Managed Device Fleet",
                subtitle = "${state.devices.size} devices visible · ${state.groups.size} groups · ${state.policies.size} policy profiles",
                badgeLabel = if (state.isLoading) "SYNCING" else "FLEET LIVE",
                badgeTone = StatusTone.INFO,
                modifier = Modifier.testTag("fleet_hero_card"),
            )

            TARMSCard {
                TARMSInputField(
                    value = state.searchQuery,
                    onValueChange = onSearchChanged,
                    label = "Search Fleet",
                    placeholder = "Model, device ID, or Android version",
                    leadingIcon = Icons.Outlined.Search,
                    modifier = Modifier.testTag("fleet_search_input"),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ACTIVE", "PAIRED", "UNPAIRED").forEach { st ->
                        FilterChip(
                            selected = state.selectedStatusFilter == st,
                            onClick = { onSelectStatus(st) },
                            label = { Text(st) },
                        )
                    }
                    state.groups.forEach { grp ->
                        FilterChip(
                            selected = state.selectedGroupId == grp.groupId,
                            onClick = { onSelectGroup(grp.groupId) },
                            label = { Text(grp.name) },
                        )
                    }
                }
                TARMSActionRow(
                    first = { mod ->
                        TARMSButton(
                            label = "Apply Filter",
                            onClick = onSearchSubmit,
                            style = TarmsButtonStyle.SECONDARY,
                            modifier = mod,
                            testTag = "fleet_apply_filter_button",
                        )
                    },
                    second = { mod ->
                        TARMSButton(
                            label = "New Group",
                            onClick = { showCreateGroupDialog = true },
                            style = TarmsButtonStyle.SECONDARY,
                            icon = Icons.Outlined.Add,
                            modifier = mod,
                            testTag = "fleet_new_group_button",
                        )
                    },
                )
            }

            state.feedbackMessage?.let { msg ->
                EmptyOrErrorStateCard(
                    title = if (state.isErrorFeedback) "Fleet Error" else "Fleet Updated",
                    description = msg,
                    isError = state.isErrorFeedback,
                    modifier = Modifier.testTag("fleet_feedback_card"),
                )
            }

            if (state.devices.isEmpty()) {
                TARMSEmptyState(
                    icon = Icons.Outlined.DevicesOther,
                    title = "No Managed Devices Found",
                    description = "Pair and register this device with an authenticated HTTPS backend to inspect multi-device fleet status.",
                )
            } else {
                state.devices.forEach { dev ->
                    val tone = when {
                        dev.stale -> StatusTone.WARNING
                        dev.hasActiveSession -> StatusTone.SUCCESS
                        else -> StatusTone.INFO
                    }
                    val statusText = when {
                        dev.stale -> "STALE"
                        dev.hasActiveSession -> "SESSION LIVE"
                        else -> dev.status
                    }
                    TARMSDeviceCard(
                        deviceName = if (dev.isCurrentDevice) "${dev.deviceModel} (This Device)" else dev.deviceModel,
                        androidSummary = "Android ${dev.androidRelease} · SDK ${dev.sdkInt}",
                        statusLabel = statusText,
                        statusTone = tone,
                        modifier = Modifier.testTag("fleet_device_${dev.deviceId}"),
                    ) {
                        KeyValueRow(key = "Device ID", value = dev.deviceId.take(16) + "…", monospaceValue = true)
                        KeyValueRow(key = "Last Seen", value = formatTimestamp(dev.lastSeenEpochMs))
                        if (dev.batteryPercent != null) {
                            KeyValueRow(key = "Battery", value = "${dev.batteryPercent}%", monospaceValue = true)
                        }
                        KeyValueRow(key = "Policy", value = dev.policyName ?: "Default")
                        KeyValueRow(key = "Tags", value = dev.tags.joinToString(", ").ifBlank { "None" })
                        KeyValueRow(key = "Open Alerts", value = dev.openAlertCount.toString(), monospaceValue = true)
                        TARMSActionRow(
                            first = { mod ->
                                TARMSButton(
                                    label = "Edit Tags",
                                    onClick = {
                                        editingTagsDeviceId = dev.deviceId
                                        editingTagsText = dev.tags.joinToString(", ")
                                    },
                                    style = TarmsButtonStyle.SECONDARY,
                                    modifier = mod,
                                )
                            },
                            second = { mod ->
                                val targetGroup = state.groups.firstOrNull { dev.deviceId !in it.deviceIds } ?: state.groups.firstOrNull()
                                TARMSButton(
                                    label = if (targetGroup != null) "Add to ${targetGroup.name.take(10)}" else "Assign Policy",
                                    onClick = {
                                        if (targetGroup != null) {
                                            onAssignDeviceToGroup(targetGroup.groupId, dev.deviceId)
                                        } else {
                                            state.policies.firstOrNull()?.let { onAssignPolicy(dev.deviceId, it.policyId) }
                                        }
                                    },
                                    enabled = targetGroup != null || state.policies.isNotEmpty(),
                                    style = TarmsButtonStyle.SECONDARY,
                                    modifier = mod,
                                )
                            },
                        )
                        if (state.policies.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.policies.forEach { policy ->
                                    FilterChip(
                                        selected = dev.policyId == policy.policyId,
                                        onClick = { onAssignPolicy(dev.deviceId, policy.policyId) },
                                        label = { Text("Policy: ${policy.name}") },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            TARMSCard(modifier = Modifier.testTag("fleet_policies_card")) {
                TARMSSectionHeader(
                    title = "Policy Profiles",
                    subtitle = "${state.policies.size} CONFIGURED",
                    icon = Icons.Outlined.Policy,
                    trailing = {
                        TARMSButton(
                            label = "New Policy",
                            onClick = { showCreatePolicyDialog = true },
                            style = TarmsButtonStyle.SUBTLE,
                            testTag = "fleet_new_policy_button",
                        )
                    },
                )
                if (state.policies.isEmpty()) {
                    Text(
                        text = "No custom policy profiles created yet. Default fail-closed session constraints apply.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    state.policies.forEach { p ->
                        KeyValueRow(
                            key = p.name,
                            value = "Max ${p.maxSessionMinutes}m · Batt>=${p.lowBatteryThresholdPct}% · Bio=${p.requireBiometric}",
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
