package com.tarms.app.domain.usecase

import com.tarms.app.domain.repository.PairingRepository
import javax.inject.Inject

class RevokeSessionUseCase @Inject constructor(
    private val pairingRepository: PairingRepository,
) {
    suspend operator fun invoke(reason: String = "Revoked by device owner") {
        pairingRepository.stopSupportSession(reason)
        pairingRepository.revokePairing(reason)
    }

    suspend fun unpairDevice(reason: String = "Device unpaired by owner") {
        pairingRepository.unpairDevice(reason)
    }
}
