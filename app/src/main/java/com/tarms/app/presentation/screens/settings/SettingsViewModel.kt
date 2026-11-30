package com.tarms.app.presentation.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.domain.model.AppSettings
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.domain.repository.ConsentRepository
import com.tarms.app.domain.repository.SettingsRepository
import com.tarms.app.domain.repository.TelegramConnectionRepository
import com.tarms.app.domain.usecase.DisconnectTelegramBotUseCase
import com.tarms.app.domain.usecase.UpdateConsentUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val consent: ConsentRecord = ConsentRecord(),
    val telegramStatus: TelegramConnectionStatus = TelegramConnectionStatus.Disconnected(),
    val isDisconnecting: Boolean = false,
    val isVerifyingTelegram: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val consentRepository: ConsentRepository,
    private val telegramConnectionRepository: TelegramConnectionRepository,
    private val disconnectTelegramBotUseCase: DisconnectTelegramBotUseCase,
    private val updateConsentUseCase: UpdateConsentUseCase,
) : ViewModel() {

    private val busyFlags = MutableStateFlow(BusyFlags())

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settings,
        consentRepository.consentRecord,
        telegramConnectionRepository.connectionState,
        busyFlags,
    ) { settings, consent, tgStatus, flags ->
        SettingsUiState(
            settings = settings,
            consent = consent,
            telegramStatus = tgStatus,
            isDisconnecting = flags.isDisconnecting,
            isVerifyingTelegram = flags.isVerifyingTelegram,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun setTheme(preference: ThemePreference) {
        viewModelScope.launch {
            settingsRepository.setThemePreference(preference)
        }
    }

    fun setSessionTimeout(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setSessionTimeoutMinutes(minutes)
        }
    }

    fun setTelemetryOptIn(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setTelemetryOptIn(enabled)
            consentRepository.updateDiagnosticsOptIn(enabled)
        }
    }

    fun verifyTelegramConnection() {
        var acquired = false
        busyFlags.update {
            if (it.isVerifyingTelegram || it.isDisconnecting) {
                it
            } else {
                acquired = true
                it.copy(isVerifyingTelegram = true)
            }
        }
        if (!acquired) return
        viewModelScope.launch {
            try {
                telegramConnectionRepository.verifyActiveConnection()
            } finally {
                busyFlags.update { it.copy(isVerifyingTelegram = false) }
            }
        }
    }

    fun disconnectTelegramBot(onDisconnected: () -> Unit) {
        var acquired = false
        busyFlags.update {
            if (it.isDisconnecting) {
                it
            } else {
                acquired = true
                it.copy(isDisconnecting = true)
            }
        }
        if (!acquired) return
        viewModelScope.launch {
            try {
                disconnectTelegramBotUseCase("Disconnected by device owner from Settings")
                onDisconnected()
            } finally {
                busyFlags.update { it.copy(isDisconnecting = false) }
            }
        }
    }

    fun resetConsentAndOnboarding(onResetComplete: () -> Unit) {
        viewModelScope.launch {
            updateConsentUseCase.revokeAll()
            settingsRepository.setOnboardingCompleted(false)
            onResetComplete()
        }
    }

    private data class BusyFlags(
        val isDisconnecting: Boolean = false,
        val isVerifyingTelegram: Boolean = false,
    )
}
