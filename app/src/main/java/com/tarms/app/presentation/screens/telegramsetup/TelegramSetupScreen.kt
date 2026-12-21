package com.tarms.app.presentation.screens.telegramsetup

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeNestedScroll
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
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.layout.ContentScale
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
import com.tarms.app.presentation.components.TARMSAnimatedDialog
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSErrorState
import com.tarms.app.presentation.components.TARMSGlassPanel
import com.tarms.app.presentation.components.TARMSInputField
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TarmsButtonStyle
import com.tarms.app.presentation.theme.TarmsSpacing

@Composable
fun TelegramSetupScreen(
    onConnectedNavigateToDashboard: () -> Unit,
    viewModel: TelegramSetupViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    TelegramSetupContent(
        state = state,
        onBotTokenChanged = viewModel::onBotTokenChanged,
        onChatIdChanged = viewModel::onChatIdChanged,
        onToggleTokenVisibility = viewModel::toggleTokenVisibility,
        onConnectClick = { viewModel.connectBot(onConnectedNavigateToDashboard) },
        onDisconnectClick = viewModel::disconnectBot,
        onConnectWithSecretClick = { viewModel.connectWithSecret(onConnectedNavigateToDashboard) },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TelegramSetupContent(
    state: TelegramSetupUiState,
    onBotTokenChanged: (String) -> Unit,
    onChatIdChanged: (String) -> Unit,
    onToggleTokenVisibility: () -> Unit,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onConnectWithSecretClick: () -> Unit = {},
) {
    val isConnected = state.connectionStatus is TelegramConnectionStatus.Connected
    val isConnecting = state.isConnecting || state.connectionStatus is TelegramConnectionStatus.Connecting
    val isBusy = isConnecting || state.isDisconnecting

    val (badgeLabel, badgeTone) = when {
        state.isDisconnecting -> "DISCONNECTING" to StatusTone.WARNING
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
            "Enter your Telegram Bot Token and Chat ID. Verified directly with Telegram over HTTPS and saved until you disconnect."
    }

    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()
    var showDisconnectDialog by rememberSaveable { mutableStateOf(false) }

    if (showDisconnectDialog) {
        TARMSAnimatedDialog(
            onDismissRequest = { showDisconnectDialog = false },
            title = stringResource(R.string.disconnect_bot_dialog_title),
            icon = Icons.Outlined.LinkOff,
            iconTint = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("telegram_disconnect_dialog"),
            body = {
                Text(
                    text = stringResource(R.string.disconnect_bot_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.disconnect_bot_botfather_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TARMSButton(
                    label = "Disconnect",
                    onClick = {
                        showDisconnectDialog = false
                        onDisconnectClick()
                    },
                    style = TarmsButtonStyle.DANGER_FILLED,
                    testTag = "telegram_disconnect_confirm_button",
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showDisconnectDialog = false },
                    modifier = Modifier.testTag("telegram_disconnect_cancel_button"),
                ) {
                    Text("Cancel")
                }
            },
        )
    }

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
                .imeNestedScroll()
                .verticalScroll(scrollState)
                .padding(horizontal = TarmsSpacing.screenHorizontal, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(TarmsSpacing.sectionGap),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .tarmsStaggeredEntrance(0),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.tarms_hero_banner),
                    contentDescription = stringResource(R.string.cd_brand_shield),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(MaterialTheme.shapes.large),
                )
            }

            HeroBannerCard(
                title = "Bot Connection Status",
                subtitle = bannerSubtitle,
                badgeLabel = badgeLabel,
                badgeTone = badgeTone,
                showArtworkBackdrop = false,
                modifier = Modifier
                    .tarmsStaggeredEntrance(1)
                    .testTag("telegram_status_card"),
            ) {
                TarmsTelegramBridgeVisual(
                    isConnected = isConnected,
                    isConnecting = isConnecting,
                )
                val connected = state.connectionStatus as? TelegramConnectionStatus.Connected
                if (connected != null) {
                    KeyValueRow(
                        key = "Bot Handle",
                        value = "@${connected.botUsername}",
                        monospaceValue = true,
                    )
                    KeyValueRow(
                        key = "Verified Chat",
                        value = "${connected.chatTitle} (${connected.chatIdMasked})",
                    )
                    KeyValueRow(
                        key = "Transport",
                        value = connected.mode.label,
                    )
                    KeyValueRow(
                        key = "Persistence",
                        value = "Saved until you disconnect",
                    )
                }
            }

            TARMSGlassPanel(
                modifier = Modifier.tarmsStaggeredEntrance(2),
            ) {
                TARMSSectionHeader(
                    title = "Bot Credentials",
                    iconPainter = painterResource(id = R.drawable.ic_tarms_terminal),
                )

                if (isConnected) {
                    TARMSButton(
                        label = if (state.isDisconnecting) "Disconnecting…" else "Disconnect",
                        onClick = { showDisconnectDialog = true },
                        style = TarmsButtonStyle.DANGER,
                        enabled = !isBusy,
                        isLoading = state.isDisconnecting,
                        loadingTestTag = "telegram_disconnecting_indicator",
                        icon = Icons.Outlined.LinkOff,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "telegram_disconnect_button",
                    )
                } else {
                    TARMSInputField(
                        value = state.botTokenInput,
                        onValueChange = onBotTokenChanged,
                        label = stringResource(R.string.label_telegram_bot_token),
                        placeholder = stringResource(R.string.placeholder_bot_token),
                        enabled = !isBusy,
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
                        enabled = !isBusy,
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
                                if (!isBusy) {
                                    onConnectClick()
                                }
                            },
                        ),
                        modifier = Modifier.testTag("telegram_chat_id_input"),
                    )

                    TARMSButton(
                        label = if (isConnecting) {
                            "Verifying Connection…"
                        } else {
                            stringResource(R.string.action_connect_bot)
                        },
                        onClick = onConnectClick,
                        enabled = !isBusy,
                        isLoading = isConnecting,
                        loadingTestTag = "telegram_connecting_indicator",
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "telegram_connect_button",
                    )

                    if (state.hasConfiguredSecret) {
                        Text(
                            text = stringResource(R.string.label_secret_configured_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("telegram_secret_hint"),
                        )
                        TARMSButton(
                            label = stringResource(R.string.action_connect_with_secret),
                            onClick = onConnectWithSecretClick,
                            style = TarmsButtonStyle.SECONDARY,
                            enabled = !isBusy,
                            icon = Icons.Outlined.Key,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "telegram_connect_secret_button",
                        )
                    }
                }
            }

            if (state.validationError != null) {
                TARMSErrorState(
                    title = "Connection Failed",
                    description = state.validationError,
                    modifier = Modifier.testTag("telegram_error_card"),
                )
            } else if (state.statusMessage != null) {
                EmptyOrErrorStateCard(
                    title = if (isConnecting) "Verifying Bot" else "Connection Update",
                    description = state.statusMessage,
                    modifier = Modifier.testTag("telegram_status_update_card"),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
