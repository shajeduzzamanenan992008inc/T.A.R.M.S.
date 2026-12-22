package com.tarms.app.command

import com.tarms.app.core.common.TimeProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class FailureCategory(val label: String) {
    PERMISSION_DENIED("Permission Denied"),
    NETWORK_UNAVAILABLE("Network Unavailable"),
    TELEGRAM_API_ERROR("Telegram API Error"),
    ANDROID_ACTION_FAILURE("Android Action Failure"),
    INVALID_COMMAND("Invalid Command"),
    TIMEOUT("Timeout"),
    DEPENDENCY_FAILURE("Dependency Failure"),
    STALE_CONTEXT("Stale Context"),
    STORAGE_FAILURE("Storage Failure"),
    UNSUPPORTED_CAPABILITY("Unsupported Capability"),
}

data class FailureAssessment(
    val category: FailureCategory,
    val safeToAutoRetry: Boolean,
    val maxRecommendedRetries: Int,
    val requiresUserAssistance: Boolean,
    val explanation: String,
    val suggestion: String,
)

data class RecoveryRecord(
    val id: String,
    val taskId: String,
    val actionName: String,
    val category: FailureCategory,
    val retryAttempted: Boolean,
    val resolved: Boolean,
    val explanation: String,
    val suggestion: String,
    val timestampEpochMs: Long,
)

/**
 * Structured failure classifier and safe recovery policy engine.
 *
 * - Classifies execution failures into 10 explicit categories.
 * - Never authorizes blind retries on high-impact actions (calls, device lock, uninstall, social actions).
 * - Maintains a bounded recovery audit trail (never storing secrets).
 */
@Singleton
class FailureRecoveryEngine @Inject constructor(
    private val timeProvider: TimeProvider,
) {
    private val historyFlow = MutableStateFlow<List<RecoveryRecord>>(emptyList())
    val recoveryHistory: StateFlow<List<RecoveryRecord>> = historyFlow.asStateFlow()

    fun classify(
        status: CommandStatus,
        actionName: String,
        message: String,
        outcomeCode: String? = null,
        isHighImpactAction: Boolean = actionName in HIGH_IMPACT_ACTIONS,
    ): FailureAssessment {
        val lower = "${message.lowercase(Locale.ROOT)} ${outcomeCode?.lowercase(Locale.ROOT).orEmpty()}"

        val category = when {
            status == CommandStatus.WAITING_FOR_PERMISSION ||
                outcomeCode == OutcomeCodes.PERMISSION_REQUIRED ||
                "permission" in lower || "denied" in lower || "accessibility" in lower ->
                FailureCategory.PERMISSION_DENIED

            outcomeCode == OutcomeCodes.TIMEOUT || "timeout" in lower || "timed out" in lower ->
                FailureCategory.TIMEOUT

            "telegram" in lower && ("http" in lower || "429" in lower || "401" in lower || "403" in lower || "bot" in lower) ->
                FailureCategory.TELEGRAM_API_ERROR

            outcomeCode == OutcomeCodes.NETWORK_ERROR || "network" in lower || "offline" in lower || "unreachable" in lower ->
                FailureCategory.NETWORK_UNAVAILABLE

            "dependency" in lower || "blocked by step" in lower || "prerequisite" in lower ->
                FailureCategory.DEPENDENCY_FAILURE

            "stale" in lower || "expired" in lower || "context" in lower ->
                FailureCategory.STALE_CONTEXT

            "storage" in lower || "datastore" in lower || "disk" in lower || "ioexception" in lower ->
                FailureCategory.STORAGE_FAILURE

            status == CommandStatus.UNSUPPORTED ||
                outcomeCode == OutcomeCodes.UNSUPPORTED ||
                "unsupported" in lower || "prohibited" in lower || "not supported" in lower ->
                FailureCategory.UNSUPPORTED_CAPABILITY

            "invalid" in lower || "unknown" in lower || "empty command" in lower || "ambiguous" in lower ->
                FailureCategory.INVALID_COMMAND

            else -> FailureCategory.ANDROID_ACTION_FAILURE
        }

        val retryAllowedByCategory = category in RETRYABLE_CATEGORIES
        val safeToAutoRetry = retryAllowedByCategory && !isHighImpactAction
        val maxRetries = if (safeToAutoRetry) {
            when (category) {
                FailureCategory.NETWORK_UNAVAILABLE,
                FailureCategory.TIMEOUT,
                FailureCategory.TELEGRAM_API_ERROR,
                -> 2
                else -> 1
            }
        } else {
            0
        }

        val requiresUser = when (category) {
            FailureCategory.PERMISSION_DENIED,
            FailureCategory.INVALID_COMMAND,
            FailureCategory.UNSUPPORTED_CAPABILITY,
            FailureCategory.DEPENDENCY_FAILURE,
            FailureCategory.STALE_CONTEXT,
            -> true
            else -> isHighImpactAction || !safeToAutoRetry
        }

        val suggestion = when (category) {
            FailureCategory.PERMISSION_DENIED ->
                "Grant the required Android permission in Permissions & Privacy or system Settings, then retry."
            FailureCategory.NETWORK_UNAVAILABLE ->
                "Check Wi-Fi or mobile data connectivity; retry when online."
            FailureCategory.TELEGRAM_API_ERROR ->
                "Verify Bot Token status, rate limits (HTTP 429), and network access to api.telegram.org."
            FailureCategory.TIMEOUT ->
                "The step exceeded its timeout limit. Verify device responsiveness before retrying."
            FailureCategory.DEPENDENCY_FAILURE ->
                "Resolve the failed prerequisite step before re-running this task."
            FailureCategory.STALE_CONTEXT ->
                "Repeat the full command with explicit app or target details."
            FailureCategory.STORAGE_FAILURE ->
                "Verify available device storage and retry after freeing space if needed."
            FailureCategory.UNSUPPORTED_CAPABILITY ->
                "Android or T.A.R.M.S. policy does not support this action directly; use the official Settings panel or approved alternative."
            FailureCategory.INVALID_COMMAND ->
                "Rephrase the command with a clear verb and target (e.g., \"set volume to 40\" or \"open YouTube\")."
            FailureCategory.ANDROID_ACTION_FAILURE ->
                if (isHighImpactAction) {
                    "High-impact action was not retried automatically to avoid duplicate side effects. Review and re-run manually."
                } else {
                    "Check target app state and device permissions, then retry once."
                }
        }

        return FailureAssessment(
            category = category,
            safeToAutoRetry = safeToAutoRetry,
            maxRecommendedRetries = maxRetries,
            requiresUserAssistance = requiresUser,
            explanation = message.ifBlank { "${category.label} occurred during $actionName." },
            suggestion = suggestion,
        )
    }

    fun recordRecovery(
        taskId: String,
        actionName: String,
        assessment: FailureAssessment,
        retryAttempted: Boolean,
        resolved: Boolean,
    ): RecoveryRecord {
        val rec = RecoveryRecord(
            id = "rec-${timeProvider.nowEpochMs()}-${historyFlow.value.size}",
            taskId = taskId,
            actionName = actionName,
            category = assessment.category,
            retryAttempted = retryAttempted,
            resolved = resolved,
            explanation = assessment.explanation,
            suggestion = assessment.suggestion,
            timestampEpochMs = timeProvider.nowEpochMs(),
        )
        historyFlow.update { current ->
            (listOf(rec) + current).take(MAX_RECOVERY_HISTORY)
        }
        return rec
    }

    fun clearHistory() {
        historyFlow.value = emptyList()
    }

    companion object {
        const val MAX_RECOVERY_HISTORY = 50

        private val RETRYABLE_CATEGORIES = setOf(
            FailureCategory.NETWORK_UNAVAILABLE,
            FailureCategory.TELEGRAM_API_ERROR,
            FailureCategory.TIMEOUT,
            FailureCategory.ANDROID_ACTION_FAILURE,
        )

        val HIGH_IMPACT_ACTIONS = setOf(
            "LOCK_DEVICE",
            "MAKE_PHONE_CALL",
            "END_PHONE_CALL",
            "REQUEST_UNINSTALL_APP",
            "DISCONNECT",
            "SOCIAL_PLATFORM_ACTION",
        )
    }
}
