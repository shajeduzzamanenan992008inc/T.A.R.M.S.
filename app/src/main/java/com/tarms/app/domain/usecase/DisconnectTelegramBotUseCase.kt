package com.tarms.app.domain.usecase

import com.tarms.app.domain.repository.PairingRepository
import com.tarms.app.domain.repository.TelegramConnectionRepository
import javax.inject.Inject

class DisconnectTelegramBotUseCase @Inject constructor(
    private val telegramConnectionRepository: TelegramConnectionRepository,
    private val pairingRepository: PairingRepository,
) {
    suspend operator fun invoke(reason: String = "Disconnected by device owner") {
        pairingRepository.stopSupportSession(reason)
        telegramConnectionRepository.disconnect(reason)
    }
}
