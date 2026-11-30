package com.tarms.app.security.pairing

import com.tarms.app.core.common.TimeProvider
import com.tarms.app.core.config.AppConfig
import com.tarms.app.domain.model.PairingCode
import java.security.SecureRandom
import java.util.UUID
import javax.inject.Inject

interface PairingCodeGenerator {
    fun generate(ttlMs: Long = AppConfig.DEFAULT_PAIRING_CODE_TTL_MS): PairingCode
}

class SecurePairingCodeGenerator @Inject constructor(
    private val timeProvider: TimeProvider,
) : PairingCodeGenerator {

    private val secureRandom = SecureRandom()

    override fun generate(ttlMs: Long): PairingCode {
        val safeTtl = ttlMs.coerceIn(MIN_TTL_MS, MAX_TTL_MS)
        val raw = CharArray(CODE_LENGTH) {
            ALPHABET[secureRandom.nextInt(ALPHABET.length)]
        }
        val formatted = "${String(raw, 0, 4)}-${String(raw, 4, 4)}"
        raw.fill('\u0000')
        val issuedAt = timeProvider.nowEpochMs()
        return PairingCode(
            code = formatted,
            issuedAtEpochMs = issuedAt,
            expiresAtEpochMs = issuedAt + safeTtl,
            codeId = UUID.randomUUID().toString(),
            maxAttempts = AppConfig.DEFAULT_MAX_PAIRING_ATTEMPTS,
        )
    }

    companion object {
        private const val ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
        private const val CODE_LENGTH = 8
        private const val MIN_TTL_MS = 60_000L
        private const val MAX_TTL_MS = 15 * 60_000L
    }
}
