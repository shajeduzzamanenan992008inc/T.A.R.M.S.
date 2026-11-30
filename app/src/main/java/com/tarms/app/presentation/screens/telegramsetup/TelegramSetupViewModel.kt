package com.tarms.app.presentation.screens.telegramsetup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.repository.SettingsRepository
import com.tarms.app.domain.repository.TelegramConnectionRepository
import com.tarms.app.domain.usecase.ConnectTelegramBotUseCase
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
    val connectionStatus: TelegramConnectionStatus = TelegramConnectionStatus.Disconnected(),
    val activeMode: TelegramConnectionMode = TelegramConnectionMode.DIRECT_HTTPS,
    val backendEndpointConfigured: Boolean = false,
    val validationError: String? = null,
    val statusMessage: String? = null,
)

@HiltViewModel
class TelegramSetupViewModel @Inject constructor(
    telegramConnectionRepository: TelegramConnectionRepository,
    settingsRepository: SettingsRepository,
    private val connectTelegramBotUseCase: ConnectTelegramBotUseCase,
) : ViewModel() {

    private val formState = MutableStateFlow(FormControls())

    val uiState: StateFlow<TelegramSetupUiState> = combine(
        telegramConnectionRepository.connectionState,
        settingsRepository.settings,
        formState,
    ) { connState, settings, form ->
        val hasBackend = settings.backendEndpointUrl.isNotBlank()
        TelegramSetupUiState(
            botTokenInput = form.botToken,
            chatIdInput = form.chatId,
            isTokenVisible = form.isTokenVisible,
            isConnecting = form.isConnecting,
            connectionStatus = connState,
            activeMode = if (hasBackend) {
                TelegramConnectionMode.BACKEND_PROXY
            } else {
                TelegramConnectionMode.DIRECT_HTTPS
            },
            backendEndpointConfigured = hasBackend,
            validationError = form.validationError,
            statusMessage = form.statusMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TelegramSetupUiState(),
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
            if (current.isConnecting) {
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

    private data class FormControls(
        val botToken: String = "",
        val chatId: String = "",
        val isTokenVisible: Boolean = false,
        val isConnecting: Boolean = false,
        val validationError: String? = null,
        val statusMessage: String? = null,
    )
}
