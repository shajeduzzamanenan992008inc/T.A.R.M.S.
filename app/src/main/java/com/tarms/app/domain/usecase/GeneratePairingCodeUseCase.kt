package com.tarms.app.domain.usecase

import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.core.config.AppConfig
import com.tarms.app.domain.model.AuditCategory
import com.tarms.app.domain.model.AuditSeverity
import com.tarms.app.domain.model.PairingCode
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.repository.AuditLogRepository
import com.tarms.app.domain.repository.ConsentRepository
import com.tarms.app.domain.repository.PairingRepository
import com.tarms.app.security.consent.ConsentPolicy
import com.tarms.app.security.pairing.PairingCodeGenerator
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class GeneratePairingCodeUseCase @Inject constructor(
    private val consentRepository: ConsentRepository,
    private val pairingRepository: PairingRepository,
    private val auditLogRepository: AuditLogRepository,
    private val consentPolicy: ConsentPolicy,
    private val codeGenerator: PairingCodeGenerator,
    private val timeProvider: TimeProvider,
) {
    suspend operator fun invoke(
        ttlMs: Long = AppConfig.DEFAULT_PAIRING_CODE_TTL_MS,
    ): AppResult<PairingCode> {
        val consent = consentRepository.consentRecord.first()
        if (!consentPolicy.isConsentCurrent(consent)) {
            auditLogRepository.append(
                category = AuditCategory.PAIRING,
                severity = AuditSeverity.SECURITY_ALERT,
                title = "Pairing Code Blocked (Consent Missing)",
                detail = "Blocked pairing code generation because explicit device-owner consent is not active.",
            )
            return AppResult.Failure(
                code = "CONSENT_REQUIRED",
                message = "Accept explicit device-owner consent before generating a pairing code.",
            )
        }

        val existing = pairingRepository.pairingState.first()
        val now = timeProvider.nowEpochMs()
        if (existing is PairingState.Paired && !existing.isExpired(now)) {
            return AppResult.Failure(
                code = "PAIRING_ALREADY_ACTIVE",
                message = "Device is already paired. Revoke or unpair the active device session before generating a new pairing code.",
            )
        }

        val generated = codeGenerator.generate(ttlMs)
        val initialState = PairingState.CodeGenerated(
            pairingCode = generated,
            attemptsUsed = 0,
            maxAttempts = generated.maxAttempts,
            isConsumed = false,
            backendInitiated = false,
        )
        pairingRepository.savePairingState(initialState)
        val initiatedResult = pairingRepository.initiatePairingOnBackend(generated)
        if (initiatedResult is AppResult.Success) {
            pairingRepository.savePairingState(initialState.copy(backendInitiated = true))
        }
        auditLogRepository.append(
            category = AuditCategory.PAIRING,
            severity = AuditSeverity.INFO,
            title = "Expiring Pairing Code Issued",
            detail = "Generated single-use pairing code ending in ${generated.code.takeLast(4)} (max ${generated.maxAttempts} attempts).",
        )
        return AppResult.Success(generated)
    }
}
