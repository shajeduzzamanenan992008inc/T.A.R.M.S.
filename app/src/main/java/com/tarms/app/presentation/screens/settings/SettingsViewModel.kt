package com.tarms.app.presentation.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.AppSettings
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.domain.repository.AdvancedManagementRepository
import com.tarms.app.domain.repository.ConsentRepository
import com.tarms.app.domain.repository.SettingsRepository
import com.tarms.app.domain.repository.TelegramConnectionRepository
import com.tarms.app.domain.usecase.DisconnectTelegramBotUseCase
import com.tarms.app.domain.usecase.UpdateConsentUseCase
import com.tarms.app.work.TarmsWorkScheduler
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
    val isSyncingAlerts: Boolean = false,
    val feedbackMessage: String? = null,
)

@HiltViewModel
class SettingsViewModel private constructor(
    private val settingsRepository: SettingsRepository,
    private val consentRepository: ConsentRepository,
    private val telegramConnectionRepository: TelegramConnectionRepository,
    private val disconnectTelegramBotUseCase: DisconnectTelegramBotUseCase,
    private val updateConsentUseCase: UpdateConsentUseCase,
    private val advancedRepository: AdvancedManagementRepository?,
    private val workScheduler: TarmsWorkScheduler?,
    @Suppress("UNUSED_PARAMETER") internalMarker: Int,
) : ViewModel() {

    @Inject
    constructor(
        settingsRepository: SettingsRepository,
        consentRepository: ConsentRepository,
        telegramConnectionRepository: TelegramConnectionRepository,
        disconnectTelegramBotUseCase: DisconnectTelegramBotUseCase,
        updateConsentUseCase: UpdateConsentUseCase,
        advancedRepository: AdvancedManagementRepository,
        workScheduler: TarmsWorkScheduler,
    ) : this(
        settingsRepository = settingsRepository,
        consentRepository = consentRepository,
        telegramConnectionRepository = telegramConnectionRepository,
        disconnectTelegramBotUseCase = disconnectTelegramBotUseCase,
        updateConsentUseCase = updateConsentUseCase,
        advancedRepository = advancedRepository as AdvancedManagementRepository?,
        workScheduler = workScheduler as TarmsWorkScheduler?,
        internalMarker = 0,
    )

    constructor(
        settingsRepository: SettingsRepository,
        consentRepository: ConsentRepository,
        telegramConnectionRepository: TelegramConnectionRepository,
        disconnectTelegramBotUseCase: DisconnectTelegramBotUseCase,
        updateConsentUseCase: UpdateConsentUseCase,
    ) : this(
        settingsRepository = settingsRepository,
        consentRepository = consentRepository,
        telegramConnectionRepository = telegramConnectionRepository,
        disconnectTelegramBotUseCase = disconnectTelegramBotUseCase,
        updateConsentUseCase = updateConsentUseCase,
        advancedRepository = null,
        workScheduler = null,
        internalMarker = 0,
    )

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
            isSyncingAlerts = flags.isSyncingAlerts,
            feedbackMessage = flags.feedbackMessage,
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

    fun setRequireBiometric(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRequireBiometricForSensitiveActions(enabled)
        }
    }

    fun setAppInventoryConsent(granted: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAppInventoryConsentGranted(granted)
        }
    }

    fun setPeriodicTelemetryReportEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPeriodicTelemetryReportEnabled(enabled)
            workScheduler?.updatePeriodicTelemetrySchedule(enabled)
            busyFlags.update {
                it.copy(feedbackMessage = if (enabled) "WorkManager 15m telemetry schedule enabled." else "WorkManager telemetry schedule cancelled.")
            }
        }
    }

    fun setLowBatteryThreshold(pct: Int) {
        viewModelScope.launch {
            val current = uiState.value.settings
            settingsRepository.setAlertThresholdPreferences(pct, current.offlineGraceSeconds)
        }
    }

    fun setOfflineGraceSeconds(seconds: Int) {
        viewModelScope.launch {
            val current = uiState.value.settings
            settingsRepository.setAlertThresholdPreferences(current.lowBatteryThresholdPct, seconds)
        }
    }

    fun syncAlertPreferencesToBackend() {
        val repo = advancedRepository ?: return
        val s = uiState.value.settings
        busyFlags.update { it.copy(isSyncingAlerts = true, feedbackMessage = null) }
        viewModelScope.launch {
            val msg = when (
                val res = repo.saveNotificationThresholds(
                    enabled = true,
                    batteryThresholdPct = s.lowBatteryThresholdPct,
                    offlineGraceSeconds = s.offlineGraceSeconds,
                    dailyReportEnabled = s.periodicTelemetryReportEnabled,
                    weeklyReportEnabled = true,
                )
            ) {
                is AppResult.Success -> "Alert thresholds synced to backend."
                is AppResult.Failure -> res.message
            }
            busyFlags.update { it.copy(isSyncingAlerts = false, feedbackMessage = msg) }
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
            workScheduler?.updatePeriodicTelemetrySchedule(false)
            onResetComplete()
        }
    }

    private data class BusyFlags(
        val isDisconnecting: Boolean = false,
        val isVerifyingTelegram: Boolean = false,
        val isSyncingAlerts: Boolean = false,
        val feedbackMessage: String? = null,
    )
}
