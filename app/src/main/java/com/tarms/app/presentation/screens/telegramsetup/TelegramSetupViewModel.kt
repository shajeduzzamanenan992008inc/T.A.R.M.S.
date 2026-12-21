package com.tarms.app.presentation.screens.telegramsetup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.core.common.AppResult
import com.tarms.app.core.config.AppConfig
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.repository.TelegramConnectionRepository
import com.tarms.app.domain.usecase.ConnectTelegramBotUseCase
import com.tarms.app.domain.usecase.DisconnectTelegramBotUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TelegramSetupUiState(
    val botTokenInput: String = "",
    val chatIdInput: String = "",
    val isTokenVisible: Boolean = false,
    val isConnecting: Boolean = false,
    val isDisconnecting: Boolean = false,
    val connectionStatus: TelegramConnectionStatus = TelegramConnectionStatus.Disconnected(),
    val validationError: String? = null,
    val statusMessage: String? = null,
    val hasConfiguredSecret: Boolean = false,
)

@HiltViewModel
class TelegramSetupViewModel @Inject constructor(
    telegramConnectionRepository: TelegramConnectionRepository,
    private val connectTelegramBotUseCase: ConnectTelegramBotUseCase,
    private val disconnectTelegramBotUseCase: DisconnectTelegramBotUseCase,
) : ViewModel() {

    private val formState = MutableStateFlow(FormControls())

    val uiState: StateFlow<TelegramSetupUiState> = combine(
        telegramConnectionRepository.connectionState,
        formState,
    ) { connState, form ->
        TelegramSetupUiState(
            botTokenInput = form.botToken,
            chatIdInput = form.chatId,
            isTokenVisible = form.isTokenVisible,
            isConnecting = form.isConnecting,
            isDisconnecting = form.isDisconnecting,
            connectionStatus = connState,
            validationError = form.validationError,
            statusMessage = form.statusMessage,
            hasConfiguredSecret = AppConfig.resolveConfiguredTelegramSecret() != null,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TelegramSetupUiState(
            hasConfiguredSecret = AppConfig.resolveConfiguredTelegramSecret() != null,
        ),
    )

    fun onBotTokenChanged(value: String) {
        formState.update { it.copy(botToken = value, validationError = null, statusMessage = null) }
    }

    fun onChatIdChanged(value: String) {
        formState.update { it.copy(chatId = value, validationError = null, statusMessage = null) }
    }

    fun toggleTokenVisibility() {
        formState.update { it.copy(isTokenVisible = !it.isTokenVisible) }
    }

    fun connectBot(onConnected: () -> Unit) {
        var snapshot: FormControls? = null
        formState.update { current ->
            if (current.isConnecting || current.isDisconnecting) {
                current
            } else {
                snapshot = current
                current.copy(
                    isConnecting = true,
                    validationError = null,
                    statusMessage = "Verifying bot token (getMe) and testing chat access…",
                )
            }
        }
        val current = snapshot ?: return

        viewModelScope.launch {
            when (val result = connectTelegramBotUseCase(current.botToken, current.chatId)) {
                is AppResult.Success -> {
                    formState.update {
                        it.copy(
                            botToken = "",
                            chatId = "",
                            isTokenVisible = false,
                            isConnecting = false,
                            validationError = null,
                            statusMessage = "Connected to @${result.data.botUsername}.",
                        )
                    }
                    onConnected()
                }
                is AppResult.Failure -> {
                    formState.update {
                        it.copy(
                            isConnecting = false,
                            validationError = result.message,
                            statusMessage = null,
                        )
                    }
                }
            }
        }
    }

    fun connectWithSecret(onConnected: () -> Unit) {
        val secretCredentials = AppConfig.resolveConfiguredTelegramSecret()
        if (secretCredentials == null) {
            formState.update {
                it.copy(
                    validationError = "App secrets TELEGRAM_BOT_TOKEN and TELEGRAM_CHAT_ID are not configured. Add them in the AI Studio Secrets panel.",
                    statusMessage = null,
                )
            }
            return
        }

        var acquired = false
        formState.update { current ->
            if (current.isConnecting || current.isDisconnecting) {
                current
            } else {
                acquired = true
                current.copy(
                    isConnecting = true,
                    validationError = null,
                    statusMessage = "Verifying configured app secret bot token (getMe) and chat access…",
                )
            }
        }
        if (!acquired) return

        viewModelScope.launch {
            when (val result = connectTelegramBotUseCase(secretCredentials.botToken, secretCredentials.chatId)) {
                is AppResult.Success -> {
                    formState.update {
                        it.copy(
                            botToken = "",
                            chatId = "",
                            isTokenVisible = false,
                            isConnecting = false,
                            validationError = null,
                            statusMessage = "Connected to @${result.data.botUsername}.",
                        )
                    }
                    onConnected()
                }
                is AppResult.Failure -> {
                    formState.update {
                        it.copy(
                            isConnecting = false,
                            validationError = result.message,
                            statusMessage = null,
                        )
                    }
                }
            }
        }
    }

    fun disconnectBot() {
        var snapshot: FormControls? = null
        formState.update { current ->
            if (current.isConnecting || current.isDisconnecting) {
                current
            } else {
                snapshot = current
                current.copy(
                    isDisconnecting = true,
                    validationError = null,
                    statusMessage = "Deleting saved Bot Token and Chat ID from this device…",
                )
            }
        }
        snapshot ?: return

        viewModelScope.launch {
            try {
                disconnectTelegramBotUseCase("Disconnected by device owner from Connect screen")
                formState.update {
                    it.copy(
                        botToken = "",
                        chatId = "",
                        isTokenVisible = false,
                        isDisconnecting = false,
                        validationError = null,
                        statusMessage = "Disconnected. Saved Bot Token and Chat ID were deleted from this device.",
                    )
                }
            } catch (e: Exception) {
                formState.update {
                    it.copy(
                        isDisconnecting = false,
                        statusMessage = null,
                        validationError = "Disconnect failed. Saved credentials may still be on this device; try again.",
                    )
                }
            }
        }
    }

    private data class FormControls(
        val botToken: String = "",
        val chatId: String = "",
        val isTokenVisible: Boolean = false,
        val isConnecting: Boolean = false,
        val isDisconnecting: Boolean = false,
        val validationError: String? = null,
        val statusMessage: String? = null,
    )
}
