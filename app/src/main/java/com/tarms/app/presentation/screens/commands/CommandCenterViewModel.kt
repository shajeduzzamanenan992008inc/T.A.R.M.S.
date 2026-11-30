package com.tarms.app.presentation.screens.commands

import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.AlertNotificationItem
import com.tarms.app.domain.model.RemoteCommandItem
import com.tarms.app.domain.repository.AdvancedManagementRepository
import com.tarms.app.domain.repository.SettingsRepository
import com.tarms.app.security.biometric.BiometricGateHelper
import com.tarms.app.security.biometric.BiometricOutcome
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CommandCenterUiState(
    val commands: List<RemoteCommandItem> = emptyList(),
    val alerts: List<AlertNotificationItem> = emptyList(),
    val requireBiometricSetting: Boolean = false,
    val isLoading: Boolean = false,
    val isBusy: Boolean = false,
    val feedbackMessage: String? = null,
    val isErrorFeedback: Boolean = false,
)

@HiltViewModel
class CommandCenterViewModel @Inject constructor(
    private val advancedRepository: AdvancedManagementRepository,
    settingsRepository: SettingsRepository,
    private val biometricGateHelper: BiometricGateHelper,
) : ViewModel() {

    private val localState = MutableStateFlow(LocalState())

    val uiState: StateFlow<CommandCenterUiState> = combine(
        settingsRepository.settings,
        localState,
    ) { settings, local ->
        CommandCenterUiState(
            commands = local.commands,
            alerts = local.alerts,
            requireBiometricSetting = settings.requireBiometricForSensitiveActions,
            isLoading = local.isLoading,
            isBusy = local.isBusy,
            feedbackMessage = local.feedbackMessage,
            isErrorFeedback = local.isErrorFeedback,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CommandCenterUiState(),
    )

    init {
        refreshAll()
    }

    fun refreshAll() {
        viewModelScope.launch {
            localState.update { it.copy(isLoading = true, feedbackMessage = null) }
            val cmdRes = advancedRepository.fetchCommands()
            val alertRes = advancedRepository.fetchAlerts()
            val err = (cmdRes as? AppResult.Failure)?.message ?: (alertRes as? AppResult.Failure)?.message
            localState.update { state ->
                state.copy(
                    commands = (cmdRes as? AppResult.Success)?.data ?: state.commands,
                    alerts = (alertRes as? AppResult.Success)?.data ?: state.alerts,
                    isLoading = false,
                    feedbackMessage = err,
                    isErrorFeedback = err != null,
                )
            }
        }
    }

    fun enqueueAllowlistedCommand(commandType: String) {
        if (localState.value.isBusy) return
        localState.update { it.copy(isBusy = true, feedbackMessage = null) }
        viewModelScope.launch {
            when (val res = advancedRepository.enqueueCommand(commandType = commandType)) {
                is AppResult.Success -> {
                    localState.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = "Command '${res.data.commandType}' created (${res.data.status}).",
                            isErrorFeedback = false,
                        )
                    }
                    refreshAll()
                }
                is AppResult.Failure -> {
                    localState.update { it.copy(isBusy = false, feedbackMessage = res.message, isErrorFeedback = true) }
                }
            }
        }
    }

    fun authorizeCommandWithOptionalBiometric(
        command: RemoteCommandItem,
        approve: Boolean,
        totpCode: String,
        activity: FragmentActivity?,
    ) {
        if (localState.value.isBusy) return
        viewModelScope.launch {
            localState.update { it.copy(isBusy = true, feedbackMessage = null) }
            val needsBio = approve && (command.requiresBiometric || uiState.value.requireBiometricSetting)
            if (needsBio) {
                if (activity == null) {
                    localState.update {
                        it.copy(isBusy = false, feedbackMessage = "Biometric prompt requires an active FragmentActivity.", isErrorFeedback = true)
                    }
                    return@launch
                }
                when (val bio = biometricGateHelper.authenticate(
                    activity = activity,
                    title = "Approve Remote Command",
                    subtitle = command.commandType,
                )) {
                    BiometricOutcome.Authenticated -> Unit
                    BiometricOutcome.Cancelled -> {
                        localState.update { it.copy(isBusy = false, feedbackMessage = "Biometric verification cancelled.", isErrorFeedback = true) }
                        return@launch
                    }
                    is BiometricOutcome.Error -> {
                        localState.update { it.copy(isBusy = false, feedbackMessage = bio.message, isErrorFeedback = true) }
                        return@launch
                    }
                    is BiometricOutcome.Unavailable -> {
                        localState.update { it.copy(isBusy = false, feedbackMessage = bio.reason, isErrorFeedback = true) }
                        return@launch
                    }
                }
            }

            when (val res = advancedRepository.authorizeCommand(command.commandId, approve, totpCode.trim())) {
                is AppResult.Success -> {
                    localState.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = "Command ${res.data.commandType} transitioned to ${res.data.status}.",
                            isErrorFeedback = false,
                        )
                    }
                    refreshAll()
                }
                is AppResult.Failure -> {
                    localState.update { it.copy(isBusy = false, feedbackMessage = res.message, isErrorFeedback = true) }
                }
            }
        }
    }

    fun markCommandExecuted(commandId: String, status: String = "COMPLETED") {
        if (localState.value.isBusy) return
        localState.update { it.copy(isBusy = true, feedbackMessage = null) }
        viewModelScope.launch {
            when (val res = advancedRepository.ackCommand(commandId, status, "Executed on owner-authorized device")) {
                is AppResult.Success -> {
                    localState.update { it.copy(isBusy = false, feedbackMessage = "Command marked ${res.data.status}.", isErrorFeedback = false) }
                    refreshAll()
                }
                is AppResult.Failure -> {
                    localState.update { it.copy(isBusy = false, feedbackMessage = res.message, isErrorFeedback = true) }
                }
            }
        }
    }

    fun acknowledgeAlert(alertId: String) {
        viewModelScope.launch {
            when (val res = advancedRepository.acknowledgeAlert(alertId)) {
                is AppResult.Success -> {
                    localState.update { it.copy(feedbackMessage = "Alert acknowledged.", isErrorFeedback = false) }
                    refreshAll()
                }
                is AppResult.Failure -> {
                    localState.update { it.copy(feedbackMessage = res.message, isErrorFeedback = true) }
                }
            }
        }
    }

    private data class LocalState(
        val commands: List<RemoteCommandItem> = emptyList(),
        val alerts: List<AlertNotificationItem> = emptyList(),
        val isLoading: Boolean = false,
        val isBusy: Boolean = false,
        val feedbackMessage: String? = null,
        val isErrorFeedback: Boolean = false,
    )
}
