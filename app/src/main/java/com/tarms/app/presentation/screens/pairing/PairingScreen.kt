package com.tarms.app.presentation.screens.pairing

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.R
import com.tarms.app.domain.model.PairingState
import com.tarms.app.presentation.animation.TarmsRadarSweep
import com.tarms.app.presentation.animation.tarmsStaggeredEntrance
import com.tarms.app.presentation.components.EmptyOrErrorStateCard
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSActionRow
import com.tarms.app.presentation.components.TARMSAnimatedDialog
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSErrorState
import com.tarms.app.presentation.components.TARMSExpandableCard
import com.tarms.app.presentation.components.TARMSGlassPanel
import com.tarms.app.presentation.components.TARMSIconButton
import com.tarms.app.presentation.components.TARMSInputField
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TarmsButtonStyle
import com.tarms.app.presentation.components.TelemetryMeter
import com.tarms.app.presentation.components.formatTimestamp
import com.tarms.app.presentation.theme.JetBrainsMonoFamily
import com.tarms.app.presentation.theme.TarmsSpacing
import kotlinx.coroutines.delay

@Composable
fun PairingScreen(
    onNavigateBack: () -> Unit,
    onOpenConnection: () -> Unit,
    onOpenPermissions: () -> Unit,
    viewModel: PairingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PairingContent(
        state = state,
        onNavigateBack = onNavigateBack,
        onOpenConnection = onOpenConnection,
        onOpenPermissions = onOpenPermissions,
        onRegisterDevice = viewModel::registerDevice,
        onRefreshAuthorization = viewModel::refreshAuthorization,
        onGenerateCode = viewModel::generateCode,
        onCodeInputChanged = viewModel::onCodeInputChanged,
        onOperatorHintChanged = viewModel::onOperatorHintChanged,
        onVerifyPairing = viewModel::verifyPairing,
        onRevokePairing = viewModel::revokePairing,
        onRequestUnpair = viewModel::requestUnpairConfirmation,
        onDismissUnpair = viewModel::dismissUnpairConfirmation,
        onConfirmUnpair = viewModel::confirmUnpairDevice,
    )
}

@Composable
fun PairingContent(
    state: PairingUiState,
    onNavigateBack: () -> Unit,
    onOpenConnection: () -> Unit,
    onOpenPermissions: () -> Unit,
    onRegisterDevice: () -> Unit,
    onRefreshAuthorization: () -> Unit,
    onGenerateCode: () -> Unit,
    onCodeInputChanged: (String) -> Unit,
    onOperatorHintChanged: (String) -> Unit,
    onVerifyPairing: () -> Unit,
    onRevokePairing: () -> Unit,
    onRequestUnpair: () -> Unit,
    onDismissUnpair: () -> Unit,
    onConfirmUnpair: () -> Unit,
) {
    val (badgeLabel, badgeTone) = when (state.pairingState) {
        is PairingState.Paired -> "PAIRED" to StatusTone.SUCCESS
        is PairingState.CodeGenerated -> "CODE ACTIVE" to StatusTone.INFO
        is PairingState.PendingVerification -> "VERIFYING" to StatusTone.WARNING
        is PairingState.Expired -> "EXPIRED" to StatusTone.WARNING
        is PairingState.Revoked -> "REVOKED" to StatusTone.NEUTRAL
        is PairingState.AuthFailed -> "AUTH FAILED" to StatusTone.ERROR
        PairingState.Unpaired -> "UNPAIRED" to StatusTone.NEUTRAL
    }

    val focusManager = LocalFocusManager.current

    if (state.showUnpairDialog) {
        TARMSAnimatedDialog(
            onDismissRequest = onDismissUnpair,
            title = "Unpair & Wipe Device Keys?",
            icon = Icons.Outlined.LinkOff,
            iconTint = MaterialTheme.colorScheme.error,
            body = {
                Text(
                    text = "Unpairing notifies the backend (best-effort), terminates any active support session, deletes local device/session credentials, and resets this device's Keystore pairing identity.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TARMSButton(
                    label = "Unpair Device",
                    onClick = onConfirmUnpair,
                    style = TarmsButtonStyle.DANGER_FILLED,
                    testTag = "pairing_unpair_confirm_button",
                )
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissUnpair,
                    modifier = Modifier.testTag("pairing_unpair_cancel_button"),
                ) {
                    Text("Cancel")
                }
            },
        )
    }

    Scaffold(
        topBar = {
            TARMSAppTopBar(
                title = "Secure Device Pairing",
                subtitle = "FAIL-CLOSED ENROLLMENT",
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
                title = "Pairing & Device Trust",
                subtitle = "Bind this device using its hardware-backed Keystore ECDSA identity and verify single-use codes against your HTTPS backend.",
                badgeLabel = badgeLabel,
                badgeTone = badgeTone,
                modifier = Modifier.tarmsStaggeredEntrance(0),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TarmsRadarSweep(
                        modifier = Modifier.size(48.dp),
                        active = state.pairingState is PairingState.CodeGenerated ||
                            state.pairingState is PairingState.PendingVerification ||
                            state.pairingState is PairingState.Paired,
                    )
                    Text(
                        text = if (state.deviceRegistration.isRegistered) {
                            "Device hardware identity is enrolled with backend trust authority."
                        } else {
                            "Register device ECDSA key before initiating backend-verified pairing."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            TARMSCard(
                modifier = Modifier
                    .tarmsStaggeredEntrance(1)
                    .testTag("pairing_device_identity_card"),
            ) {
                TARMSSectionHeader(
                    title = "Device Cryptographic Identity",
                    icon = Icons.Outlined.VerifiedUser,
                )
                KeyValueRow(
                    key = "Device ID",
                    value = state.localDeviceId.ifBlank { "Initializing…" },
                    monospaceValue = true,
                )
                KeyValueRow(
                    key = "Key Fingerprint",
                    value = state.localKeyFingerprint.ifBlank { "ECDSA P-256" },
                    monospaceValue = true,
                )
                KeyValueRow(
                    key = "Backend Enrollment",
                    value = if (state.deviceRegistration.isRegistered) "REGISTERED" else "NOT REGISTERED",
                )
                TARMSActionRow(
                    first = { mod ->
                        TARMSButton(
                            label = "Register",
                            onClick = onRegisterDevice,
                            style = TarmsButtonStyle.SECONDARY,
                            enabled = state.backendConfigured && !state.isBusy,
                            icon = Icons.Outlined.VerifiedUser,
                            modifier = mod,
                            testTag = "pairing_register_device_button",
                        )
                    },
                    second = { mod ->
                        TARMSButton(
                            label = "Refresh Auth",
                            onClick = onRefreshAuthorization,
                            style = TarmsButtonStyle.SECONDARY,
                            enabled = state.backendConfigured && state.deviceRegistration.isRegistered && !state.isBusy,
                            icon = Icons.Outlined.Refresh,
                            modifier = mod,
                            testTag = "pairing_refresh_auth_button",
                        )
                    },
                )
            }

            if (!state.consent.isAccepted) {
                TARMSErrorState(
                    title = "Owner Consent Required",
                    description = "Pairing is locked until explicit device-owner consent is active.",
                    actionLabel = "Open Permissions & Consent",
                    actionTestTag = "pairing_open_permissions_button",
                    onAction = onOpenPermissions,
                )
            }

            if (!state.backendConfigured) {
                EmptyOrErrorStateCard(
                    title = "HTTPS Backend Not Configured",
                    description = "You can generate expiring pairing codes locally now, while server-side verification fails closed until an HTTPS backend URL is set in Connection Status.",
                    actionLabel = "Configure HTTPS Backend",
                    actionTestTag = "pairing_open_connection_button",
                    onAction = onOpenConnection,
                )
            }

            when (val pairing = state.pairingState) {
                is PairingState.CodeGenerated -> {
                    val context = LocalContext.current
                    var copiedFeedback by remember(pairing.pairingCode.code) { mutableStateOf(false) }
                    LaunchedEffect(copiedFeedback) {
                        if (copiedFeedback) {
                            delay(1_800L)
                            copiedFeedback = false
                        }
                    }
                    TARMSGlassPanel {
                        TARMSSectionHeader(
                            title = "Active Single-Use Pairing Code",
                            icon = Icons.Outlined.Key,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = pairing.pairingCode.code,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pairing_generated_code_text"),
                            )
                            TARMSIconButton(
                                icon = if (copiedFeedback) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_code),
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(
                                        ClipData.newPlainText("T.A.R.M.S. Pairing Code", pairing.pairingCode.code),
                                    )
                                    copiedFeedback = true
                                },
                                modifier = Modifier.testTag("pairing_copy_code_button"),
                            )
                        }
                        if (copiedFeedback) {
                            Text(
                                text = "Pairing code copied to clipboard.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        TelemetryMeter(
                            label = "Code Window Remaining",
                            valueText = "${state.remainingSeconds}s",
                            progress = (state.remainingSeconds / 300f).coerceIn(0f, 1f),
                        )
                        KeyValueRow(
                            key = "Attempts Used",
                            value = "${pairing.attemptsUsed} / ${pairing.maxAttempts}",
                            monospaceValue = true,
                        )
                        KeyValueRow(
                            key = "Backend Initiated",
                            value = if (pairing.backendInitiated) "Synced with server" else "Local only",
                        )
                        KeyValueRow(
                            key = "Issued At",
                            value = formatTimestamp(pairing.pairingCode.issuedAtEpochMs),
                        )
                    }
                }
                is PairingState.Paired -> {
                    TARMSGlassPanel {
                        TARMSSectionHeader(
                            title = "Authorized Pairing Session",
                            icon = Icons.Outlined.VerifiedUser,
                        )
                        KeyValueRow(key = "Operator", value = pairing.operatorLabel)
                        KeyValueRow(key = "Session ID", value = pairing.sessionId.take(12) + "…", monospaceValue = true)
                        if (pairing.deviceId.isNotBlank()) {
                            KeyValueRow(key = "Bound Device", value = pairing.deviceId.take(14) + "…", monospaceValue = true)
                        }
                        KeyValueRow(key = "Expires", value = formatTimestamp(pairing.expiresAtEpochMs))
                        KeyValueRow(key = "Last Verified", value = formatTimestamp(pairing.lastServerVerifiedAtEpochMs))
                        KeyValueRow(key = "Scopes", value = pairing.grantedScopes.joinToString { it.label })
                    }
                }
                is PairingState.AuthFailed -> {
                    TARMSErrorState(
                        title = "Authorization Failed (${pairing.code})",
                        description = pairing.message,
                    )
                }
                is PairingState.Expired -> {
                    TARMSErrorState(
                        title = "Pairing Code Expired",
                        description = pairing.reason,
                    )
                }
                is PairingState.Revoked -> {
                    EmptyOrErrorStateCard(
                        icon = Icons.Outlined.LinkOff,
                        title = "Pairing Revoked",
                        description = "${pairing.reason} (${formatTimestamp(pairing.revokedAtEpochMs)})",
                    )
                }
                PairingState.Unpaired,
                is PairingState.PendingVerification -> Unit
            }

            TARMSCard(modifier = Modifier.tarmsStaggeredEntrance(2)) {
                TARMSSectionHeader(
                    title = "Step 1 — Generate Expiring Code",
                    icon = Icons.Outlined.Key,
                )
                TARMSButton(
                    label = "Generate 5-Minute Pairing Code",
                    onClick = onGenerateCode,
                    enabled = state.consent.isAccepted && !state.isBusy,
                    icon = Icons.Outlined.Key,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pairing_generate_button",
                )

                TARMSSectionHeader(
                    title = "Step 2 — Verify Session with Backend",
                    icon = Icons.Outlined.VerifiedUser,
                )
                TARMSInputField(
                    value = state.codeInput,
                    onValueChange = onCodeInputChanged,
                    label = "Pairing Code (XXXX-XXXX)",
                    placeholder = "Enter single-use pairing code",
                    leadingIcon = Icons.Outlined.Pin,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) },
                    ),
                    modifier = Modifier.testTag("pairing_code_input"),
                )
                TARMSInputField(
                    value = state.operatorHintInput,
                    onValueChange = onOperatorHintChanged,
                    label = "Authorized Operator Label (Optional)",
                    placeholder = "Support Desk Lead",
                    leadingIcon = Icons.Outlined.Badge,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            if (state.consent.isAccepted && !state.isBusy) {
                                onVerifyPairing()
                            }
                        },
                    ),
                    modifier = Modifier.testTag("pairing_operator_input"),
                )
                TARMSActionRow(
                    first = { mod ->
                        TARMSButton(
                            label = if (state.isBusy) "Verifying…" else "Verify Pairing",
                            onClick = onVerifyPairing,
                            enabled = state.consent.isAccepted && !state.isBusy,
                            isLoading = state.isBusy,
                            modifier = mod,
                            testTag = "pairing_verify_button",
                        )
                    },
                    second = { mod ->
                        TARMSButton(
                            label = "Revoke",
                            onClick = onRevokePairing,
                            style = TarmsButtonStyle.DANGER,
                            enabled = !state.isBusy,
                            modifier = mod,
                            testTag = "pairing_revoke_button",
                        )
                    },
                )
                TARMSButton(
                    label = "Unpair Device & Wipe Keys",
                    onClick = onRequestUnpair,
                    style = TarmsButtonStyle.DANGER,
                    enabled = !state.isBusy,
                    icon = Icons.Outlined.LinkOff,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pairing_unpair_button",
                )
            }

            TARMSExpandableCard(
                title = "Enrollment & Keystore Protocol Details",
                subtitle = "ECDSA P-256 · SINGLE-USE TTL",
                icon = Icons.Outlined.Lock,
                testTag = "pairing_protocol_expandable_card",
                modifier = Modifier.tarmsStaggeredEntrance(3),
            ) {
                Text(
                    text = "Every pairing request is signed using a hardware-backed ECDSA P-256 key inside Android Keystore. Codes expire automatically after 5 minutes or 3 failed verification attempts, and unpairing rotates the cryptographic identity.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            state.feedbackMessage?.let { msg ->
                EmptyOrErrorStateCard(
                    title = if (state.isErrorFeedback) "Verification Notice" else "Pairing Update",
                    description = msg,
                    isError = state.isErrorFeedback,
                    modifier = Modifier.testTag("pairing_feedback_card"),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
