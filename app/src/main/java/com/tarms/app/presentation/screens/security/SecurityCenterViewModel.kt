package com.tarms.app.presentation.screens.security

import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.MaintenanceWindowItem
import com.tarms.app.domain.model.SecurityStatusSummary
import com.tarms.app.domain.model.TotpEnrollmentResult
import com.tarms.app.domain.repository.AdvancedManagementRepository
import com.tarms.app.domain.repository.SettingsRepository
import com.tarms.app.security.biometric.BiometricAvailability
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

data class SecurityCenterUiState(
    val securityStatus: SecurityStatusSummary? = null,
    val maintenanceWindows: List<MaintenanceWindowItem> = emptyList(),
    val enrollment: TotpEnrollmentResult? = null,
    val requireBiometricSetting: Boolean = false,
    val biometricAvailabilityLabel: String = "Checking…",
    val biometricAvailable: Boolean = false,
    val isLoading: Boolean = false,
    val isBusy: Boolean = false,
    val feedbackMessage: String? = null,
    val isErrorFeedback: Boolean = false,
)

@HiltViewModel
class SecurityCenterViewModel @Inject constructor(
    private val advancedRepository: AdvancedManagementRepository,
    private val settingsRepository: SettingsRepository,
    private val biometricGateHelper: BiometricGateHelper,
) : ViewModel() {

    private val localState = MutableStateFlow(LocalState())

    val uiState: StateFlow<SecurityCenterUiState> = combine(
        settingsRepository.settings,
        localState,
    ) { settings, local ->
        val bioAvail = biometricGateHelper.checkAvailability()
        SecurityCenterUiState(
            securityStatus = local.securityStatus,
            maintenanceWindows = local.maintenanceWindows,
            enrollment = local.enrollment,
            requireBiometricSetting = settings.requireBiometricForSensitiveActions,
            biometricAvailable = bioAvail is BiometricAvailability.Available,
            biometricAvailabilityLabel = when (bioAvail) {
                BiometricAvailability.Available -> "Strong Biometric / Device Credential Ready"
                is BiometricAvailability.Unavailable -> bioAvail.reason
            },
            isLoading = local.isLoading,
            isBusy = local.isBusy,
            feedbackMessage = local.feedbackMessage,
            isErrorFeedback = local.isErrorFeedback,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SecurityCenterUiState(),
    )

    init {
        refreshAll()
    }

    fun refreshAll() {
        viewModelScope.launch {
            localState.update { it.copy(isLoading = true, feedbackMessage = null) }
            val secRes = advancedRepository.fetchSecurityStatus()
            val mwRes = advancedRepository.fetchMaintenanceWindows()
            val err = (secRes as? AppResult.Failure)?.message ?: (mwRes as? AppResult.Failure)?.message
            localState.update { state ->
                state.copy(
                    securityStatus = (secRes as? AppResult.Success)?.data ?: state.securityStatus,
                    maintenanceWindows = (mwRes as? AppResult.Success)?.data ?: state.maintenanceWindows,
                    isLoading = false,
                    feedbackMessage = err,
                    isErrorFeedback = err != null,
                )
            }
        }
    }

    fun setRequireBiometric(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRequireBiometricForSensitiveActions(enabled)
            localState.update {
                it.copy(
                    feedbackMessage = if (enabled) "Biometric gate enabled for sensitive approvals." else "Biometric gate disabled.",
                    isErrorFeedback = false,
                )
            }
        }
    }

    fun testBiometricPrompt(activity: FragmentActivity?) {
        if (activity == null) {
            localState.update { it.copy(feedbackMessage = "Active FragmentActivity required for BiometricPrompt.", isErrorFeedback = true) }
            return
        }
        viewModelScope.launch {
            when (val res = biometricGateHelper.authenticate(
                activity = activity,
                title = "Verify Owner Identity",
                subtitle = "T.A.R.M.S. Biometric Security Check",
            )) {
                BiometricOutcome.Authenticated -> localState.update {
                    it.copy(feedbackMessage = "Hardware biometric / device credential verified.", isErrorFeedback = false)
                }
                BiometricOutcome.Cancelled -> localState.update {
                    it.copy(feedbackMessage = "Biometric verification cancelled by owner.", isErrorFeedback = true)
                }
                is BiometricOutcome.Error -> localState.update {
                    it.copy(feedbackMessage = res.message, isErrorFeedback = true)
                }
                is BiometricOutcome.Unavailable -> localState.update {
                    it.copy(feedbackMessage = res.reason, isErrorFeedback = true)
                }
            }
        }
    }

    fun enrollTotp() {
        if (localState.value.isBusy) return
        localState.update { it.copy(isBusy = true, feedbackMessage = null) }
        viewModelScope.launch {
            when (val res = advancedRepository.enrollTotp()) {
                is AppResult.Success -> {
                    localState.update {
                        it.copy(
                            isBusy = false,
                            enrollment = res.data,
                            feedbackMessage = "TOTP secret & single-use backup codes generated. Enter a 6-digit code to activate 2FA.",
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

    fun verifyTotp(code: String) {
        if (code.isBlank() || localState.value.isBusy) return
        localState.update { it.copy(isBusy = true, feedbackMessage = null) }
        viewModelScope.launch {
            when (val res = advancedRepository.verifyTotp(code.trim())) {
                is AppResult.Success -> {
                    localState.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = "Owner 2FA verified (${res.data} backup codes remaining).",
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

    fun disableTotp(code: String) {
        if (code.isBlank() || localState.value.isBusy) return
        localState.update { it.copy(isBusy = true, feedbackMessage = null) }
        viewModelScope.launch {
            when (val res = advancedRepository.disableTotp(code.trim())) {
                is AppResult.Success -> {
                    localState.update {
                        it.copy(
                            isBusy = false,
                            enrollment = null,
                            feedbackMessage = "Owner 2FA disabled.",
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

    fun createTimeLimitedGrant(granteeLabel: String, scope: String, durationMinutes: Int, reason: String) {
        if (granteeLabel.isBlank() || localState.value.isBusy) return
        localState.update { it.copy(isBusy = true, feedbackMessage = null) }
        viewModelScope.launch {
            when (val res = advancedRepository.createTimeLimitedGrant(granteeLabel.trim(), scope, durationMinutes, reason.trim())) {
                is AppResult.Success -> {
                    localState.update {
                        it.copy(isBusy = false, feedbackMessage = "Time-limited grant issued to ${res.data.granteeLabel}.", isErrorFeedback = false)
                    }
                    refreshAll()
                }
                is AppResult.Failure -> {
                    localState.update { it.copy(isBusy = false, feedbackMessage = res.message, isErrorFeedback = true) }
                }
            }
        }
    }

    fun revokeGrant(grantId: String) {
        viewModelScope.launch {
            when (val res = advancedRepository.revokeTimeLimitedGrant(grantId)) {
                is AppResult.Success -> {
                    localState.update { it.copy(feedbackMessage = "Time-limited grant revoked.", isErrorFeedback = false) }
                    refreshAll()
                }
                is AppResult.Failure -> localState.update { it.copy(feedbackMessage = res.message, isErrorFeedback = true) }
            }
        }
    }

    fun acknowledgeSecurityEvent(eventId: String) {
        viewModelScope.launch {
            when (val res = advancedRepository.acknowledgeSecurityEvent(eventId)) {
                is AppResult.Success -> {
                    localState.update { it.copy(feedbackMessage = "Security rule alert acknowledged.", isErrorFeedback = false) }
                    refreshAll()
                }
                is AppResult.Failure -> localState.update { it.copy(feedbackMessage = res.message, isErrorFeedback = true) }
            }
        }
    }

    fun createMaintenanceWindow(name: String, durationMinutes: Int, suppressOffline: Boolean, suppressBattery: Boolean) {
        if (name.isBlank() || localState.value.isBusy) return
        localState.update { it.copy(isBusy = true, feedbackMessage = null) }
        viewModelScope.launch {
            when (val res = advancedRepository.createMaintenanceWindow(name.trim(), durationMinutes, suppressOffline, suppressBattery)) {
                is AppResult.Success -> {
                    localState.update {
                        it.copy(isBusy = false, feedbackMessage = "Maintenance window '${res.data.name}' scheduled.", isErrorFeedback = false)
                    }
                    refreshAll()
                }
                is AppResult.Failure -> {
                    localState.update { it.copy(isBusy = false, feedbackMessage = res.message, isErrorFeedback = true) }
                }
            }
        }
    }

    fun deactivateMaintenanceWindow(windowId: String) {
        viewModelScope.launch {
            when (val res = advancedRepository.deactivateMaintenanceWindow(windowId)) {
                is AppResult.Success -> {
                    localState.update { it.copy(feedbackMessage = "Maintenance window deactivated.", isErrorFeedback = false) }
                    refreshAll()
                }
                is AppResult.Failure -> localState.update { it.copy(feedbackMessage = res.message, isErrorFeedback = true) }
            }
        }
    }

    private data class LocalState(
        val securityStatus: SecurityStatusSummary? = null,
        val maintenanceWindows: List<MaintenanceWindowItem> = emptyList(),
        val enrollment: TotpEnrollmentResult? = null,
        val isLoading: Boolean = false,
        val isBusy: Boolean = false,
        val feedbackMessage: String? = null,
        val isErrorFeedback: Boolean = false,
    )
}
