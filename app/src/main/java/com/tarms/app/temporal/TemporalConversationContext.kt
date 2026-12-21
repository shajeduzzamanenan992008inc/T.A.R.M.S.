package com.tarms.app.temporal

import com.tarms.app.control.registry.CommandOrigin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class PendingTemporalConfirmation(
    val commandId: String,
    val actionId: String,
    val origin: CommandOrigin,
    val senderChatId: String?,
    val summary: String,
    val createdAtEpochMs: Long,
)

/**
 * Short-lived in-memory conversational context enabling multi-turn clarification
 * (e.g., "শুক্রবার একটা reminder দাও" -> "সকাল ৯টা") and conversational confirmation
 * (e.g., "হ্যাঁ" / "yes" / "না" / "cancel") across Voice, Text, and Telegram.
 */
@Singleton
class TemporalConversationContext @Inject constructor() {
    private val pendingFollowUpState = MutableStateFlow<PendingTemporalFollowUp?>(null)
    val pendingFollowUpFlow: StateFlow<PendingTemporalFollowUp?> = pendingFollowUpState.asStateFlow()

    private val pendingConfirmationState = MutableStateFlow<PendingTemporalConfirmation?>(null)
    val pendingConfirmationFlow: StateFlow<PendingTemporalConfirmation?> = pendingConfirmationState.asStateFlow()

    fun setPendingFollowUp(followUp: PendingTemporalFollowUp) {
        pendingFollowUpState.value = followUp
    }

    fun getActiveFollowUp(nowEpochMs: Long): PendingTemporalFollowUp? {
        val current = pendingFollowUpState.value ?: return null
        if (nowEpochMs - current.createdAtEpochMs > CONTEXT_TTL_MS) {
            pendingFollowUpState.value = null
            return null
        }
        return current
    }

    fun clearFollowUp() {
        pendingFollowUpState.value = null
    }

    fun setPendingConfirmation(confirmation: PendingTemporalConfirmation) {
        pendingConfirmationState.value = confirmation
    }

    fun getActiveConfirmation(nowEpochMs: Long): PendingTemporalConfirmation? {
        val current = pendingConfirmationState.value ?: return null
        if (nowEpochMs - current.createdAtEpochMs > CONTEXT_TTL_MS) {
            pendingConfirmationState.value = null
            return null
        }
        return current
    }

    fun clearConfirmation() {
        pendingConfirmationState.value = null
    }

    fun clearAll() {
        pendingFollowUpState.value = null
        pendingConfirmationState.value = null
    }

    companion object {
        const val CONTEXT_TTL_MS = 2 * 60 * 1000L

        private val AFFIRMATIVE_TOKENS = setOf(
            "yes", "y", "yeah", "yep", "confirm", "confirmed", "ok", "okay", "approve", "proceed",
            "হ্যাঁ", "হ্যা", "জি", "ঠিক আছে", "নিশ্চিত", "কনফার্ম", "করো", "দাও", "ha", "haa", "ji", "thik ache",
        )
        private val NEGATIVE_TOKENS = setOf(
            "no", "n", "nope", "cancel", "stop", "deny", "abort", "nevermind",
            "না", "বাতিল", "বাদ দাও", "ক্যানসেল", "na", "nah", "batil",
        )

        fun parseConfirmationReply(rawText: String): Boolean? {
            val cleaned = rawText.trim().lowercase().trimEnd('.', '!', '?', '।')
            if (cleaned in AFFIRMATIVE_TOKENS) return true
            if (cleaned in NEGATIVE_TOKENS) return false
            return null
        }
    }
}
