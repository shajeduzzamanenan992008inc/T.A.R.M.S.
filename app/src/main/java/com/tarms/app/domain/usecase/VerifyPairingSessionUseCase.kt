package com.tarms.app.domain.usecase

import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.domain.model.AuditCategory
import com.tarms.app.domain.model.AuditSeverity
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.repository.AuditLogRepository
import com.tarms.app.domain.repository.ConsentRepository
import com.tarms.app.domain.repository.PairingRepository
import com.tarms.app.security.consent.ConsentPolicy
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.validation.ValidationResult
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class VerifyPairingSessionUseCase @Inject constructor(
    private val consentRepository: ConsentRepository,
    private val pairingRepository: PairingRepository,
    private val auditLogRepository: AuditLogRepository,
    private val consentPolicy: ConsentPolicy,
    private val securityValidator: SecurityValidator,
    private val timeProvider: TimeProvider,
) {
    suspend operator fun invoke(
        rawCode: String,
        operatorHint: String,
    ): AppResult<PairingState.Paired> {
        val consent = consentRepository.consentRecord.first()
        if (!consentPolicy.isConsentCurrent(consent)) {
            auditLogRepository.append(
                category = AuditCategory.PAIRING,
                severity = AuditSeverity.SECURITY_ALERT,
                title = "Pairing Verification Denied",
                detail = "Verification failed closed: owner consent is missing or outdated.",
            )
            return AppResult.Failure(
                code = "CONSENT_REQUIRED",
                message = "Owner consent must be active before verifying a pairing session.",
            )
        }

        val normalizedCode = rawCode.trim().uppercase()
        when (val formatResult = securityValidator.validatePairingCodeFormat(normalizedCode)) {
            is ValidationResult.Invalid -> {
                return AppResult.Failure(formatResult.code, formatResult.reason)
            }
            ValidationResult.Valid -> Unit
        }

        val now = timeProvider.nowEpochMs()
        val currentState = pairingRepository.pairingState.first()
        if (currentState is PairingState.Paired && !currentState.isExpired(now)) {
            auditLogRepository.append(
                category = AuditCategory.PAIRING,
                severity = AuditSeverity.SECURITY_ALERT,
                title = "Duplicate Pairing Blocked",
                detail = "Rejected pairing verification while an active session already exists.",
            )
            return AppResult.Failure(
                code = "PAIRING_ALREADY_ACTIVE",
                message = "An active paired session already exists. Revoke or unpair first.",
            )
        }

        if (currentState is PairingState.CodeGenerated) {
            if (currentState.isConsumed) {
                auditLogRepository.append(
                    category = AuditCategory.PAIRING,
                    severity = AuditSeverity.SECURITY_ALERT,
                    title = "Pairing Replay Blocked",
                    detail = "Rejected reuse of a single-use pairing code.",
                )
                return AppResult.Failure(
                    code = "PAIRING_CODE_REPLAY",
                    message = "This single-use pairing code has already been consumed. Generate a new code.",
                )
            }
            if (currentState.attemptsUsed >= currentState.maxAttempts) {
                pairingRepository.savePairingState(
                    PairingState.AuthFailed(
                        code = "PAIRING_ATTEMPTS_EXCEEDED",
                        message = "Maximum pairing attempts exceeded. Generate a fresh pairing code.",
                    ),
                )
                auditLogRepository.append(
                    category = AuditCategory.PAIRING,
                    severity = AuditSeverity.SECURITY_ALERT,
                    title = "Pairing Attempts Exceeded",
                    detail = "Blocked pairing verification after reaching ${currentState.maxAttempts} attempts.",
                )
                return AppResult.Failure(
                    code = "PAIRING_ATTEMPTS_EXCEEDED",
                    message = "Maximum pairing attempts exceeded. Generate a fresh pairing code.",
                )
            }
            val activeCheck = securityValidator.validatePairingCodeActive(
                pairingCode = currentState.pairingCode,
                nowEpochMs = now,
            )
            if (activeCheck is ValidationResult.Invalid) {
                pairingRepository.savePairingState(
                    PairingState.Expired(
                        expiredAtEpochMs = now,
                        reason = activeCheck.reason,
                    ),
                )
                auditLogRepository.append(
                    category = AuditCategory.PAIRING,
                    severity = AuditSeverity.WARNING,
                    title = "Pairing Code Expired",
                    detail = activeCheck.reason,
                )
                return AppResult.Failure(activeCheck.code, activeCheck.reason)
            }
            if (currentState.pairingCode.code != normalizedCode) {
                val nextAttempts = currentState.attemptsUsed + 1
                if (nextAttempts >= currentState.maxAttempts) {
                    pairingRepository.savePairingState(
                        PairingState.AuthFailed(
                            code = "PAIRING_ATTEMPTS_EXCEEDED",
                            message = "Too many mismatched pairing attempts. Generate a fresh code.",
                        ),
                    )
                    auditLogRepository.append(
                        category = AuditCategory.PAIRING,
                        severity = AuditSeverity.SECURITY_ALERT,
                        title = "Pairing Attempts Exceeded",
                        detail = "Exhausted ${currentState.maxAttempts} verification attempts with mismatched codes.",
                    )
                    return AppResult.Failure(
                        code = "PAIRING_ATTEMPTS_EXCEEDED",
                        message = "Too many mismatched pairing attempts. Generate a fresh code.",
                    )
                }
                pairingRepository.savePairingState(currentState.copy(attemptsUsed = nextAttempts))
                return AppResult.Failure(
                    code = "PAIRING_CODE_MISMATCH",
                    message = "Entered code does not match the active pairing code (${currentState.maxAttempts - nextAttempts} attempts left).",
                )
            }
        }

        return pairingRepository.verifyWithBackend(normalizedCode, operatorHint.trim())
    }
}
