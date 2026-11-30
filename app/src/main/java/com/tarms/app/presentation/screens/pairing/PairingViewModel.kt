package com.tarms.app.presentation.screens.pairing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.DeviceRegistrationSummary
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.repository.ConsentRepository
import com.tarms.app.domain.repository.PairingRepository
import com.tarms.app.domain.repository.SettingsRepository
import com.tarms.app.domain.usecase.GeneratePairingCodeUseCase
import com.tarms.app.domain.usecase.RevokeSessionUseCase
import com.tarms.app.domain.usecase.VerifyPairingSessionUseCase
import com.tarms.app.security.identity.DeviceIdentityManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.coroutineContext

data class PairingUiState(
    val pairingState: PairingState = PairingState.Unpaired,
    val consent: ConsentRecord = ConsentRecord(),
    val deviceRegistration: DeviceRegistrationSummary = DeviceRegistrationSummary(),
    val localDeviceId: String = "",
    val localKeyFingerprint: String = "",
    val backendConfigured: Boolean = false,
    val operatorHintInput: String = "",
    val codeInput: String = "",
    val remainingSeconds: Long = 0L,
    val isBusy: Boolean = false,
    val showUnpairDialog: Boolean = false,
    val feedbackMessage: String? = null,
    val isErrorFeedback: Boolean = false,
)

@HiltViewModel
class PairingViewModel @Inject constructor(
    private val pairingRepository: PairingRepository,
    consentRepository: ConsentRepository,
    settingsRepository: SettingsRepository,
    private val generatePairingCodeUseCase: GeneratePairingCodeUseCase,
    private val verifyPairingSessionUseCase: VerifyPairingSessionUseCase,
    private val revokeSessionUseCase: RevokeSessionUseCase,
    private val deviceIdentityManager: DeviceIdentityManager,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val localControls = MutableStateFlow(LocalControls())

    init {
        val identity = try {
            deviceIdentityManager.getOrCreateDeviceIdentity()
        } catch (_: Exception) {
            null
        }
        if (identity != null) {
            localControls.update {
                it.copy(
                    localDeviceId = identity.deviceId,
                    localKeyFingerprint = identity.publicKeyFingerprint,
                )
            }
        }
        viewModelScope.launch {
            pairingRepository.pairingState
                .map { it is PairingState.CodeGenerated }
                .distinctUntilChanged()
                .collectLatest { isCodeActive ->
                    if (isCodeActive) {
                        while (coroutineContext.isActive) {
                            delay(1_000L)
                            localControls.update { it.copy(nowEpochMs = timeProvider.nowEpochMs()) }
                        }
                    }
                }
        }
    }

    val uiState: StateFlow<PairingUiState> = combine(
        pairingRepository.pairingState,
        pairingRepository.deviceRegistration,
        consentRepository.consentRecord,
        settingsRepository.settings,
        localControls,
    ) { pairing, registration, consent, settings, local ->
        val remaining = if (pairing is PairingState.CodeGenerated) {
            pairing.pairingCode.remainingSeconds(local.nowEpochMs)
        } else {
            0L
        }
        PairingUiState(
            pairingState = pairing,
            consent = consent,
            deviceRegistration = registration,
            localDeviceId = local.localDeviceId.ifBlank { registration.deviceId },
            localKeyFingerprint = local.localKeyFingerprint.ifBlank { registration.publicKeyFingerprint },
            backendConfigured = settings.backendEndpointUrl.isNotBlank(),
            operatorHintInput = local.operatorHint,
            codeInput = local.codeInput,
            remainingSeconds = remaining,
            isBusy = local.isBusy,
            showUnpairDialog = local.showUnpairDialog,
            feedbackMessage = local.feedbackMessage,
            isErrorFeedback = local.isErrorFeedback,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PairingUiState(),
    )

    fun onOperatorHintChanged(value: String) {
        localControls.update { it.copy(operatorHint = value, feedbackMessage = null) }
    }

    fun onCodeInputChanged(value: String) {
        localControls.update { it.copy(codeInput = value.uppercase(), feedbackMessage = null) }
    }

    private fun acquireBusy(clearDialog: Boolean = false): Boolean {
        var acquired = false
        localControls.update { current ->
            if (current.isBusy) {
                current
            } else {
                acquired = true
                current.copy(
                    isBusy = true,
                    showUnpairDialog = if (clearDialog) false else current.showUnpairDialog,
                    feedbackMessage = null,
                )
            }
        }
        return acquired
    }

    fun registerDevice() {
        if (!acquireBusy()) return
        viewModelScope.launch {
            when (val result = pairingRepository.ensureDeviceRegistered()) {
                is AppResult.Success -> {
                    localControls.update {
                        it.copy(
                            isBusy = false,
                            localDeviceId = result.data.deviceId,
                            localKeyFingerprint = result.data.publicKeyFingerprint,
                            feedbackMessage = "Keystore device identity registered (${result.data.deviceId.take(12)}…).",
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

    fun refreshAuthorization() {
        if (!acquireBusy()) return
        viewModelScope.launch {
            when (val result = pairingRepository.refreshAuthorizationStatus()) {
                is AppResult.Success -> {
                    localControls.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = when (val s = result.data) {
                                is PairingState.Paired -> "Server confirmed active pairing for ${s.operatorLabel}."
                                is PairingState.Revoked -> "Backend reported revocation: ${s.reason}"
                                is PairingState.Expired -> "Backend reported expiration: ${s.reason}"
                                else -> "Device authorization status refreshed."
                            },
                            isErrorFeedback = result.data !is PairingState.Paired,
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

    fun generateCode() {
        if (!acquireBusy()) return
        viewModelScope.launch {
            when (val result = generatePairingCodeUseCase()) {
                is AppResult.Success -> {
                    localControls.update {
                        it.copy(
                            isBusy = false,
                            codeInput = result.data.code,
                            nowEpochMs = timeProvider.nowEpochMs(),
                            feedbackMessage = "Single-use expiring pairing code generated. Share only with an authorized operator.",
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

    fun verifyPairing() {
        if (!acquireBusy()) return
        val snapshot = localControls.value
        val codeToVerify = snapshot.codeInput.ifBlank {
            (uiState.value.pairingState as? PairingState.CodeGenerated)?.pairingCode?.code.orEmpty()
        }
        viewModelScope.launch {
            when (val result = verifyPairingSessionUseCase(codeToVerify, snapshot.operatorHint)) {
                is AppResult.Success -> {
                    localControls.update {
                        it.copy(
                            isBusy = false,
                            localDeviceId = result.data.deviceId.ifBlank { it.localDeviceId },
                            localKeyFingerprint = result.data.keyFingerprint.ifBlank { it.localKeyFingerprint },
                            feedbackMessage = "Device paired successfully with ${result.data.operatorLabel}.",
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

    fun revokePairing() {
        if (!acquireBusy()) return
        viewModelScope.launch {
            revokeSessionUseCase("Pairing revoked by device owner")
            localControls.update {
                it.copy(
                    isBusy = false,
                    codeInput = "",
                    feedbackMessage = "Pairing revoked. Remote access is disabled.",
                    isErrorFeedback = false,
                )
            }
        }
    }

    fun requestUnpairConfirmation() {
        localControls.update { it.copy(showUnpairDialog = true) }
    }

    fun dismissUnpairConfirmation() {
        localControls.update { it.copy(showUnpairDialog = false) }
    }

    fun confirmUnpairDevice() {
        if (!acquireBusy(clearDialog = true)) return
        viewModelScope.launch {
            revokeSessionUseCase.unpairDevice("Device unpaired by owner")
            val rotatedIdentity = try {
                deviceIdentityManager.getOrCreateDeviceIdentity()
            } catch (_: Exception) {
                null
            }
            localControls.update {
                it.copy(
                    isBusy = false,
                    codeInput = "",
                    localDeviceId = rotatedIdentity?.deviceId.orEmpty(),
                    localKeyFingerprint = rotatedIdentity?.publicKeyFingerprint.orEmpty(),
                    feedbackMessage = "Device unpaired cleanly. Keystore identity rotated and stored device tokens wiped.",
                    isErrorFeedback = false,
                )
            }
        }
    }

    private data class LocalControls(
        val operatorHint: String = "",
        val codeInput: String = "",
        val localDeviceId: String = "",
        val localKeyFingerprint: String = "",
        val isBusy: Boolean = false,
        val showUnpairDialog: Boolean = false,
        val feedbackMessage: String? = null,
        val isErrorFeedback: Boolean = false,
        val nowEpochMs: Long = System.currentTimeMillis(),
    )
}
