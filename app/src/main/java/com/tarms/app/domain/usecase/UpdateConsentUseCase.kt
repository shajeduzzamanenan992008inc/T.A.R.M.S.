package com.tarms.app.domain.usecase

import com.tarms.app.domain.repository.ConsentRepository
import com.tarms.app.domain.repository.PairingRepository
import com.tarms.app.domain.repository.SettingsRepository
import javax.inject.Inject

class UpdateConsentUseCase @Inject constructor(
    private val consentRepository: ConsentRepository,
    private val pairingRepository: PairingRepository,
    private val settingsRepository: SettingsRepository,
) {
    suspend fun accept(allowDiagnostics: Boolean, allowSessionNotifications: Boolean) {
        consentRepository.acceptConsent(allowDiagnostics, allowSessionNotifications)
        settingsRepository.setTelemetryOptIn(allowDiagnostics)
        settingsRepository.setOnboardingCompleted(true)
    }

    suspend fun revokeAll() {
        pairingRepository.stopSupportSession("Consent revoked by device owner")
        pairingRepository.revokePairing("Consent revoked by device owner")
        settingsRepository.setTelemetryOptIn(false)
        consentRepository.revokeAllConsent()
    }
}
