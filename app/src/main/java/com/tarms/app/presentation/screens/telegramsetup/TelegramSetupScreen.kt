package com.tarms.app.presentation.screens.telegramsetup

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.R
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.presentation.animation.TarmsTelegramBridgeVisual
import com.tarms.app.presentation.animation.tarmsStaggeredEntrance
import com.tarms.app.presentation.components.EmptyOrErrorStateCard
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSErrorState
import com.tarms.app.presentation.components.TARMSGlassPanel
import com.tarms.app.presentation.components.TARMSInputField
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TarmsButtonStyle
import com.tarms.app.presentation.theme.TarmsSpacing

@Composable
fun TelegramSetupScreen(
    onConnectedNavigateToDashboard: () -> Unit,
    onOpenBackendSettings: () -> Unit,
    viewModel: TelegramSetupViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    TelegramSetupContent(
        state = state,
        onBotTokenChanged = viewModel::onBotTokenChanged,
        onChatIdChanged = viewModel::onChatIdChanged,
        onToggleTokenVisibility = viewModel::toggleTokenVisibility,
        onConnectClick = { viewModel.connectBot(onConnectedNavigateToDashboard) },
        onOpenBackendSettings = onOpenBackendSettings,
    )
}

@Composable
fun TelegramSetupContent(
    state: TelegramSetupUiState,
    onBotTokenChanged: (String) -> Unit,
    onChatIdChanged: (String) -> Unit,
    onToggleTokenVisibility: () -> Unit,
    onConnectClick: () -> Unit,
    onOpenBackendSettings: () -> Unit,
) {
    val isConnected = state.connectionStatus is TelegramConnectionStatus.Connected
    val isConnecting = state.isConnecting || state.connectionStatus is TelegramConnectionStatus.Connecting

    val (badgeLabel, badgeTone) = when {
        isConnecting -> "VERIFYING" to StatusTone.INFO
        isConnected -> "CONNECTED" to StatusTone.SUCCESS
        state.validationError != null || state.connectionStatus is TelegramConnectionStatus.Failed ->
            "CONNECTION FAILED" to StatusTone.ERROR
        else -> "DISCONNECTED" to StatusTone.NEUTRAL
    }

    val bannerSubtitle = when (val conn = state.connectionStatus) {
        is TelegramConnectionStatus.Connected ->
            "Verified @${conn.botUsername} via ${conn.mode.label}."
        is TelegramConnectionStatus.Failed -> conn.message
        TelegramConnectionStatus.Connecting ->
            "Checking Telegram bot identity (getMe), chat reachability (getChat), and safe delivery…"
        is TelegramConnectionStatus.Disconnected ->
            "Enter your Telegram Bot Token and Chat ID to verify and establish an encrypted T.A.R.M.S. connection."
    }

    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TARMSAppTopBar(
                title = stringResource(R.string.title_connect_telegram_bot),
                subtitle = stringResource(R.string.app_name),
                actions = {
                    Image(
                        painter = painterResource(id = R.drawable.ic_tarms_emblem),
                        contentDescription = stringResource(R.string.cd_brand_shield),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .size(28.dp),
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
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(scrollState)
                .padding(horizontal = TarmsSpacing.screenHorizontal, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(TarmsSpacing.sectionGap),
        ) {
            HeroBannerCard(
                title = "Bot Connection Status",
                subtitle = bannerSubtitle,
                badgeLabel = badgeLabel,
                badgeTone = badgeTone,
                modifier = Modifier
                    .tarmsStaggeredEntrance(0)
                    .testTag("telegram_status_card"),
            ) {
                TarmsTelegramBridgeVisual(
                    isConnected = isConnected,
                    isConnecting = isConnecting,
                )
                KeyValueRow(
                    key = "Transport Mode",
                    value = state.activeMode.label,
                )
                KeyValueRow(
                    key = "Local Vault",
                    value = "Android Keystore AES-256-GCM",
                )
            }

            TARMSGlassPanel(
                modifier = Modifier.tarmsStaggeredEntrance(1),
            ) {
                TARMSSectionHeader(
                    title = "Bot Credentials",
                    iconPainter = painterResource(id = R.drawable.ic_tarms_terminal),
                )

                TARMSInputField(
                    value = state.botTokenInput,
                    onValueChange = onBotTokenChanged,
                    label = stringResource(R.string.label_telegram_bot_token),
                    placeholder = stringResource(R.string.placeholder_bot_token),
                    enabled = !state.isConnecting,
                    isError = state.validationError != null,
                    leadingIcon = Icons.Outlined.Key,
                    visualTransformation = if (state.isTokenVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) },
                    ),
                    trailingIcon = {
                        IconButton(
                            onClick = onToggleTokenVisibility,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("telegram_token_visibility_toggle"),
                        ) {
                            Icon(
                                imageVector = if (state.isTokenVisible) {
                                    Icons.Outlined.VisibilityOff
                                } else {
                                    Icons.Outlined.Visibility
                                },
                                contentDescription = stringResource(
                                    if (state.isTokenVisible) {
                                        R.string.cd_hide_token
                                    } else {
                                        R.string.cd_show_token
                                    },
                                ),
                            )
                        }
                    },
                    modifier = Modifier.testTag("telegram_bot_token_input"),
                )

                TARMSInputField(
                    value = state.chatIdInput,
                    onValueChange = onChatIdChanged,
                    label = stringResource(R.string.label_telegram_chat_id),
                    placeholder = stringResource(R.string.placeholder_chat_id),
                    enabled = !state.isConnecting,
                    isError = state.validationError != null,
                    leadingIcon = Icons.Outlined.Badge,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            if (!state.isConnecting) {
                                onConnectClick()
                            }
                        },
                    ),
                    modifier = Modifier.testTag("telegram_chat_id_input"),
                )

                TARMSButton(
                    label = if (state.isConnecting) {
                        "Verifying Connection…"
                    } else {
                        stringResource(R.string.action_connect_bot)
                    },
                    onClick = onConnectClick,
                    enabled = !state.isConnecting,
                    isLoading = state.isConnecting,
                    loadingTestTag = "telegram_connecting_indicator",
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "telegram_connect_button",
                )
            }

            if (state.validationError != null) {
                TARMSErrorState(
                    title = "Connection Failed",
                    description = state.validationError,
                    modifier = Modifier.testTag("telegram_error_card"),
                )
            } else if (state.statusMessage != null) {
                EmptyOrErrorStateCard(
                    title = if (state.isConnecting) "Verifying Bot" else "Connection Update",
                    description = state.statusMessage,
                    modifier = Modifier.testTag("telegram_status_update_card"),
                )
            }

            TARMSCard(modifier = Modifier.tarmsStaggeredEntrance(2)) {
                TARMSSectionHeader(
                    title = "How Verification & Encryption Work",
                    icon = Icons.Outlined.Lock,
                )
                Text(
                    text = "T.A.R.M.S. validates your token format, verifies bot identity via Telegram getMe, verifies Chat ID reachability, and runs a safe communication probe over HTTPS. Credentials are saved only after verification succeeds using Android Keystore AES-256-GCM encryption—never in plaintext storage or logs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TARMSButton(
                    label = if (state.backendEndpointConfigured) {
                        "HTTPS Backend Proxy Configured"
                    } else {
                        "Configure HTTPS Backend Proxy (Optional)"
                    },
                    onClick = onOpenBackendSettings,
                    style = TarmsButtonStyle.SECONDARY,
                    icon = Icons.Outlined.CloudSync,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "telegram_open_proxy_settings_button",
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
