package com.tarms.app.presentation.screens.connection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.ConnectionStatusSnapshot
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.repository.ConnectionRepository
import com.tarms.app.domain.repository.SettingsRepository
import com.tarms.app.domain.repository.TelegramConnectionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ConnectionUiState(
    val snapshot: ConnectionStatusSnapshot = ConnectionStatusSnapshot(backendBaseUrl = ""),
    val telegramStatus: TelegramConnectionStatus = TelegramConnectionStatus.Disconnected(),
    val endpointInput: String = "",
    val isBusy: Boolean = false,
    val feedbackMessage: String? = null,
    val isErrorFeedback: Boolean = false,
)

@HiltViewModel
class ConnectionViewModel @Inject constructor(
    private val connectionRepository: ConnectionRepository,
    private val settingsRepository: SettingsRepository,
    telegramConnectionRepository: TelegramConnectionRepository,
) : ViewModel() {

    private val localControls = MutableStateFlow(LocalControls())

    val uiState: StateFlow<ConnectionUiState> = combine(
        connectionRepository.connectionSnapshot,
        telegramConnectionRepository.connectionState,
        localControls,
    ) { snapshot, tgStatus, local ->
        val input = if (local.hasEditedInput) local.endpointInput else snapshot.backendBaseUrl
        ConnectionUiState(
            snapshot = snapshot,
            telegramStatus = tgStatus,
            endpointInput = input,
            isBusy = local.isBusy,
            feedbackMessage = local.feedbackMessage,
            isErrorFeedback = local.isErrorFeedback,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ConnectionUiState(),
    )

    init {
        viewModelScope.launch {
            val saved = settingsRepository.settings.first().backendEndpointUrl
            localControls.update { it.copy(endpointInput = saved) }
        }
    }

    fun onEndpointChanged(value: String) {
        localControls.update {
            it.copy(
                endpointInput = value,
                hasEditedInput = true,
                feedbackMessage = null,
            )
        }
    }

    private fun acquireBusy(): Boolean {
        var acquired = false
        localControls.update { current ->
            if (current.isBusy) {
                current
            } else {
                acquired = true
                current.copy(isBusy = true, feedbackMessage = null)
            }
        }
        return acquired
    }

    fun saveEndpoint() {
        if (!acquireBusy()) return
        val rawUrl = localControls.value.endpointInput
        viewModelScope.launch {
            when (val result = settingsRepository.setBackendEndpointUrl(rawUrl)) {
                is AppResult.Success -> {
                    localControls.update {
                        it.copy(
                            endpointInput = result.data,
                            hasEditedInput = false,
                            isBusy = false,
                            feedbackMessage = if (result.data.isEmpty()) {
                                "Backend endpoint cleared. Connection remains fail-closed."
                            } else {
                                "HTTPS backend endpoint saved."
                            },
                            isErrorFeedback = false,
                        )
                    }
                }
                is AppResult.Failure -> {
                    localControls.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = result.message,
                            isErrorFeedback = true,
                        )
                    }
                }
            }
        }
    }

    fun checkHealth() {
        if (!acquireBusy()) return
        viewModelScope.launch {
            when (val result = connectionRepository.checkHealth()) {
                is AppResult.Success -> {
                    localControls.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = "HTTPS health check succeeded.",
                            isErrorFeedback = false,
                        )
                    }
                }
                is AppResult.Failure -> {
                    localControls.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = result.message,
                            isErrorFeedback = true,
                        )
                    }
                }
            }
        }
    }

    private data class LocalControls(
        val endpointInput: String = "",
        val hasEditedInput: Boolean = false,
        val isBusy: Boolean = false,
        val feedbackMessage: String? = null,
        val isErrorFeedback: Boolean = false,
    )
}
