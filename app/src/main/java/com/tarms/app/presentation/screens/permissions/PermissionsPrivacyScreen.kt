package com.tarms.app.presentation.screens.permissions

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tarms.app.R
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.domain.model.PermissionState
import com.tarms.app.presentation.animation.tarmsStaggeredEntrance
import com.tarms.app.presentation.components.EmptyOrErrorStateCard
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSGlassPanel
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TARMSStatusIndicator
import com.tarms.app.presentation.components.TarmsButtonStyle
import com.tarms.app.presentation.components.formatTimestamp
import com.tarms.app.presentation.theme.TarmsSpacing

@Composable
fun PermissionsPrivacyScreen(
    onNavigateBack: () -> Unit,
    viewModel: PermissionsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onNotificationPermissionResult(granted)
    }

    // Automatically refresh permission readiness whenever the user returns from Android Settings.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    PermissionsPrivacyContent(
        state = state,
        onNavigateBack = onNavigateBack,
        onDiagnosticsChanged = viewModel::setDiagnosticsSharing,
        onSessionNotificationsChanged = viewModel::setSessionNotificationsOptIn,
        onRevokeAllConsent = viewModel::revokeAllConsent,
        onGrantOwnerConsent = viewModel::grantOwnerConsent,
        onRequestNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onRequestWriteSettings = {
            runCatching { context.startActivity(viewModel.writeSettingsIntent()) }
        },
        onRequestAccessibility = {
            runCatching { context.startActivity(viewModel.accessibilitySettingsIntent()) }
        },
        onRequestDeviceAdmin = {
            runCatching { context.startActivity(viewModel.deviceAdminIntent()) }
        },
        onOpenAppSettings = {
            runCatching { context.startActivity(viewModel.appSettingsIntent()) }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PermissionsPrivacyContent(
    state: PermissionsUiState,
    onNavigateBack: () -> Unit,
    onDiagnosticsChanged: (Boolean) -> Unit,
    onSessionNotificationsChanged: (Boolean) -> Unit,
    onRevokeAllConsent: () -> Unit,
    onGrantOwnerConsent: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestWriteSettings: () -> Unit = {},
    onRequestAccessibility: () -> Unit = {},
    onRequestDeviceAdmin: () -> Unit = {},
    onOpenAppSettings: () -> Unit = {},
) {
    var showAccessibilityDisclosure by remember { mutableStateOf(false) }

    if (showAccessibilityDisclosure) {
        AlertDialog(
            onDismissRequest = { showAccessibilityDisclosure = false },
            icon = {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Outlined.AccessibilityNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = {
                Text(text = stringResource(R.string.accessibility_disclosure_title))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.accessibility_disclosure_body),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(R.string.accessibility_disclosure_bullets),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAccessibilityDisclosure = false
                        onRequestAccessibility()
                    },
                    modifier = Modifier.testTag("accessibility_disclosure_agree_button"),
                ) {
                    Text(text = stringResource(R.string.accessibility_disclosure_agree))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAccessibilityDisclosure = false },
                    modifier = Modifier.testTag("accessibility_disclosure_cancel_button"),
                ) {
                    Text(text = stringResource(R.string.accessibility_disclosure_cancel))
                }
            },
        )
    }

    Scaffold(
        topBar = {
            TARMSAppTopBar(
                title = "Permissions & Privacy",
                subtitle = "LEAST-PRIVILEGE GOVERNANCE",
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
                title = "Device Owner Consent",
                subtitle = "Connecting Telegram does not automatically grant Android permissions. Grant each permission below via official Android dialogs; status updates automatically when you return.",
                badgeLabel = if (state.consent.isAccepted) "CONSENT ACTIVE" else "CONSENT REVOKED",
                badgeTone = if (state.consent.isAccepted) StatusTone.SUCCESS else StatusTone.WARNING,
                modifier = Modifier.tarmsStaggeredEntrance(0),
            ) {
                KeyValueRow(key = "Policy Version", value = state.consent.policyVersion, monospaceValue = true)
                KeyValueRow(key = "Accepted At", value = formatTimestamp(state.consent.acceptedAtEpochMs))
            }

            TARMSGlassPanel(modifier = Modifier.tarmsStaggeredEntrance(1)) {
                TARMSSectionHeader(
                    title = "Owner Privacy Controls",
                    icon = Icons.Outlined.PrivacyTip,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Diagnostics Sharing",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Allow read-only hardware, battery, and storage metrics when explicitly requested.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.consent.allowDiagnosticsSharing,
                        onCheckedChange = onDiagnosticsChanged,
                        modifier = Modifier.testTag("permissions_diagnostics_switch"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Session Visibility Alerts",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Show explicit status indicators whenever remote support is active.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.consent.allowSessionNotifications,
                        onCheckedChange = onSessionNotificationsChanged,
                        modifier = Modifier.testTag("permissions_notifications_switch"),
                    )
                }

                if (state.consent.isAccepted) {
                    TARMSButton(
                        label = "Revoke Consent & Lock All Sessions",
                        onClick = onRevokeAllConsent,
                        style = TarmsButtonStyle.DANGER,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "permissions_revoke_consent_button",
                    )
                } else {
                    TARMSButton(
                        label = "Accept Owner Consent Policy",
                        onClick = onGrantOwnerConsent,
                        style = TarmsButtonStyle.PRIMARY,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "permissions_accept_consent_button",
                    )
                }
            }

            TARMSCard(modifier = Modifier.tarmsStaggeredEntrance(2)) {
                TARMSSectionHeader(
                    title = "Manifest, Runtime & Special Permissions",
                    icon = Icons.Outlined.Lock,
                )
                state.permissionItems.forEach { item ->
                    val (label, tone) = when {
                        item.id == "media_projection" -> "SYSTEM PROMPT" to StatusTone.INFO
                        item.state == PermissionState.GRANTED -> "GRANTED" to StatusTone.SUCCESS
                        item.state == PermissionState.DENIED -> "DENIED" to StatusTone.WARNING
                        item.state == PermissionState.NOT_REQUIRED_ON_OS -> "OS N/A" to StatusTone.INFO
                        else -> "EXCLUDED" to StatusTone.ERROR
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("permission_item_${item.id}"),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                itemVerticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.padding(end = 8.dp),
                                )
                                TARMSStatusIndicator(label = label, tone = tone)
                            }
                            Text(
                                text = item.manifestName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = item.rationale,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            when {
                                item.id == "notifications" &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    item.state != PermissionState.GRANTED -> {
                                    TARMSButton(
                                        label = "Grant Notification Permission",
                                        onClick = onRequestNotifications,
                                        icon = Icons.Outlined.NotificationsActive,
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "permissions_request_notifications_button",
                                    )
                                }
                                item.id == "write_settings" && item.state != PermissionState.GRANTED -> {
                                    TARMSButton(
                                        label = "Allow Brightness Control",
                                        onClick = onRequestWriteSettings,
                                        style = TarmsButtonStyle.SECONDARY,
                                        icon = Icons.Outlined.BrightnessMedium,
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "permissions_request_write_settings_button",
                                    )
                                }
                                item.id == "accessibility" && item.state != PermissionState.GRANTED -> {
                                    TARMSButton(
                                        label = "Open Accessibility Settings",
                                        onClick = { showAccessibilityDisclosure = true },
                                        style = TarmsButtonStyle.SECONDARY,
                                        icon = Icons.Outlined.AccessibilityNew,
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "permissions_request_accessibility_button",
                                    )
                                }
                                item.id == "device_admin" && item.state != PermissionState.GRANTED -> {
                                    TARMSButton(
                                        label = "Enable Device Lock Admin",
                                        onClick = onRequestDeviceAdmin,
                                        style = TarmsButtonStyle.SECONDARY,
                                        icon = Icons.Outlined.Lock,
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "permissions_request_device_admin_button",
                                    )
                                }
                            }
                        }
                    }
                }
                TARMSButton(
                    label = "Open Android App Settings",
                    onClick = onOpenAppSettings,
                    style = TarmsButtonStyle.SECONDARY,
                    icon = Icons.Outlined.Settings,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "permissions_open_app_settings_button",
                )
            }

            TARMSCard(
                accentColor = MaterialTheme.colorScheme.error,
                modifier = Modifier.tarmsStaggeredEntrance(3),
            ) {
                TARMSSectionHeader(
                    title = "Permanently Excluded Capabilities",
                    icon = Icons.Outlined.Block,
                    iconTint = MaterialTheme.colorScheme.error,
                )
                state.excludedCapabilities.forEach { excluded ->
                    Text(
                        text = "• $excluded",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            state.feedbackMessage?.let { msg ->
                EmptyOrErrorStateCard(
                    title = "Privacy Update",
                    description = msg,
                    modifier = Modifier.testTag("permissions_feedback_card"),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
