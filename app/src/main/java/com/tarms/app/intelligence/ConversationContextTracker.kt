package com.tarms.app.intelligence

import com.tarms.app.command.CommandAction
import com.tarms.app.command.DeviceMode
import com.tarms.app.command.MediaControlCommand
import com.tarms.app.command.TranslatedCommand
import com.tarms.app.command.VolumeDirection
import com.tarms.app.core.common.TimeProvider
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Minimal, time-limited, session-isolated, command-only conversation context tracker.
 *
 * Privacy guarantee:
 * - Stores ONLY structured [CommandAction] metadata, timestamps, session IDs, and optional task IDs.
 * - Never stores private phone data, raw chats, contacts, SMS, passwords, PINs, or Bot Tokens.
 * - Strictly isolates sessions so one session's context never leaks into another.
 * - Automatically expires after [contextTtlMs] (default 2 minutes).
 * - Immediately cleared on ambiguity, emergency stop, disconnect, or owner memory disable.
 */
data class ContextHistoryEntry(
    val action: CommandAction,
    val recordedAtEpochMs: Long,
    val sessionId: String = ConversationContextTracker.DEFAULT_SESSION_ID,
    val taskId: String? = null,
)

data class MemoryInspectionSnapshot(
    val sessionId: String,
    val memoryEnabled: Boolean,
    val ttlMs: Long,
    val activeEntryCount: Int,
    val totalSessionCount: Int,
    val lastActionName: String?,
    val entries: List<ContextHistoryEntry>,
)

@Serializable
private data class PersistedContextEntry(
    val kind: String,
    val value: String,
    val recordedAtEpochMs: Long,
    val sessionId: String,
    val taskId: String? = null,
)

@Serializable
private data class PersistedContextBundle(
    val version: Int = 1,
    val memoryEnabled: Boolean = true,
    val entries: List<PersistedContextEntry> = emptyList(),
)

@Singleton
class ConversationContextTracker @Inject constructor(
    private val timeProvider: TimeProvider,
) {
    private val lock = Any()
    private val sessions = LinkedHashMap<String, ArrayDeque<ContextHistoryEntry>>()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Volatile
    private var memoryEnabledFlag: Boolean = true

    var contextTtlMs: Long = DEFAULT_CONTEXT_TTL_MS

    val isMemoryEnabled: Boolean
        get() = memoryEnabledFlag

    /**
     * Enables or disables short-term command context memory.
     * Disabling immediately clears all stored context across every session.
     */
    fun setMemoryEnabled(enabled: Boolean) {
        synchronized(lock) {
            memoryEnabledFlag = enabled
            if (!enabled) {
                clearAllLocked()
            }
        }
    }

    /**
     * Records an executed eligible command to support short follow-ups.
     */
    fun recordAction(action: CommandAction) {
        recordAction(action = action, sessionId = DEFAULT_SESSION_ID, taskId = null)
    }

    /**
     * Session- and task-scoped context recorder with consecutive deduplication.
     */
    fun recordAction(
        action: CommandAction,
        sessionId: String = DEFAULT_SESSION_ID,
        taskId: String? = null,
    ) {
        val safeSession = normalizeSessionId(sessionId)
        synchronized(lock) {
            when (action) {
                CommandAction.EmergencyStop,
                CommandAction.Disconnect,
                is CommandAction.Ambiguous,
                is CommandAction.Unknown,
                is CommandAction.Prohibited,
                -> {
                    clearSessionLocked(safeSession)
                }
                is CommandAction.OpenApp,
                is CommandAction.OpenAppAndSearch,
                is CommandAction.OpenUrl,
                is CommandAction.MediaControl,
                is CommandAction.SetVolume,
                is CommandAction.AdjustVolume,
                is CommandAction.SetBrightness,
                is CommandAction.AdjustBrightness,
                is CommandAction.SetWifi,
                is CommandAction.SetBluetooth,
                is CommandAction.SetFlashlight,
                is CommandAction.SetAutoRotation,
                is CommandAction.SetDeviceMode,
                -> {
                    if (!memoryEnabledFlag) return
                    val now = timeProvider.nowEpochMs()
                    val queue = sessions.getOrPut(safeSession) { ArrayDeque() }
                    pruneExpiredLocked(queue, now)

                    // Deduplicate consecutive identical action in the same session by refreshing timestamp.
                    val last = queue.lastOrNull()
                    if (last != null && last.action == action && last.taskId == taskId) {
                        queue.removeLast()
                    }
                    queue.addLast(
                        ContextHistoryEntry(
                            action = action,
                            recordedAtEpochMs = now,
                            sessionId = safeSession,
                            taskId = taskId,
                        ),
                    )
                    while (queue.size > MAX_HISTORY_ENTRIES) {
                        queue.removeFirst()
                    }
                    while (sessions.size > MAX_SESSIONS) {
                        val oldestKey = sessions.entries.first().key
                        sessions.remove(oldestKey)
                    }
                }
                else -> Unit
            }
        }
    }

    /**
     * Attempts to resolve a short contextual follow-up phrase using the unexpired previous action
     * within the specified isolated [sessionId].
     */
    fun resolveFollowUp(rawText: String, baseTranslation: TranslatedCommand? = null): TranslatedCommand? =
        resolveFollowUp(rawText = rawText, baseTranslation = baseTranslation, sessionId = DEFAULT_SESSION_ID)

    fun resolveFollowUp(
        rawText: String,
        baseTranslation: TranslatedCommand? = null,
        sessionId: String = DEFAULT_SESSION_ID,
    ): TranslatedCommand? {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return null
        val safeSession = normalizeSessionId(sessionId)

        val prev = synchronized(lock) {
            if (!memoryEnabledFlag) return null
            val queue = sessions[safeSession] ?: return null
            pruneExpiredLocked(queue, timeProvider.nowEpochMs())
            queue.lastOrNull()?.action ?: return null
        }

        val normalized = trimmed.lowercase(Locale.ROOT)
            .replace(PUNCT_REGEX, " ")
            .replace(SPACE_REGEX, " ")
            .trim()
        val tokens = normalized.split(' ').filter { it.isNotBlank() }
        if (tokens.isEmpty()) return null

        // 1. Self-correction after opening an app: "na chrome kholo" / "no open chrome".
        val isCorrectionPrefix = tokens.first() in CORRECTION_PREFIXES
        if (isCorrectionPrefix && baseTranslation != null && baseTranslation.action is CommandAction.OpenApp) {
            val cleanedQuery = baseTranslation.action.appQuery
                .split(' ')
                .dropWhile { it.lowercase(Locale.ROOT) in CORRECTION_PREFIXES }
                .joinToString(" ")
                .trim()
            if (cleanedQuery.isNotEmpty()) {
                return baseTranslation.copy(
                    action = CommandAction.OpenApp(cleanedQuery),
                    confidence = maxOf(baseTranslation.confidence, 0.90f),
                    translatorEngine = "hybrid-context-v4",
                )
            }
        }

        // 2. Relative follow-up ("aro komao", "aro barao", "ektu komao", "lower", "higher", "dim it").
        val isDecrease = tokens.any { it in DECREASE_WORDS }
        val isIncrease = tokens.any { it in INCREASE_WORDS }
        val hasFollowUpCue = tokens.size <= 3 && (tokens.any { it in FOLLOW_UP_CUES } || tokens.size == 1)

        if (isDecrease && isIncrease) {
            clear(safeSession)
            return null
        }

        if (hasFollowUpCue && (isDecrease || isIncrease)) {
            val direction = if (isIncrease) VolumeDirection.UP else VolumeDirection.DOWN
            return when (prev) {
                is CommandAction.SetVolume,
                is CommandAction.AdjustVolume,
                -> TranslatedCommand(
                    action = CommandAction.AdjustVolume(direction),
                    confidence = 0.88f,
                    translatorEngine = "hybrid-context-v4",
                )
                is CommandAction.SetBrightness,
                is CommandAction.AdjustBrightness,
                -> TranslatedCommand(
                    action = CommandAction.AdjustBrightness(direction),
                    confidence = 0.88f,
                    translatorEngine = "hybrid-context-v4",
                )
                else -> null
            }
        }

        // 3. Bare or pronoun toggle flip follow-up: "off koro" / "on koro" / "turn it off" / "eta bondho koro".
        val isToggleFollowUpLength = tokens.size <= 2 ||
            (tokens.size == 3 && tokens.any { it in setOf("it", "that", "this", "eta", "oita") })
        val wantsOn = isToggleFollowUpLength && tokens.any { it in setOf("on", "enable", "chalu") }
        val wantsOff = isToggleFollowUpLength && tokens.any { it in setOf("off", "disable", "bondho", "bondo") }
        if (wantsOn xor wantsOff) {
            val targetEnabled = wantsOn
            return when (prev) {
                is CommandAction.SetWifi -> TranslatedCommand(CommandAction.SetWifi(targetEnabled), 0.86f, "hybrid-context-v4")
                is CommandAction.SetBluetooth -> TranslatedCommand(CommandAction.SetBluetooth(targetEnabled), 0.86f, "hybrid-context-v4")
                is CommandAction.SetFlashlight -> TranslatedCommand(CommandAction.SetFlashlight(targetEnabled), 0.86f, "hybrid-context-v4")
                is CommandAction.SetAutoRotation -> TranslatedCommand(CommandAction.SetAutoRotation(targetEnabled), 0.86f, "hybrid-context-v4")
                else -> null
            }
        }

        // 4. Bare numeric value right after volume/brightness ("na 40", "make it 30", "30%").
        if (tokens.size <= 3) {
            val number = NUMBER_ONLY_REGEX.find(normalized)?.groupValues?.get(1)?.toIntOrNull()
            if (number != null && number in 0..100 && tokens.none { it in setOf("volume", "brightness", "tap", "swipe") }) {
                return when (prev) {
                    is CommandAction.SetVolume, is CommandAction.AdjustVolume ->
                        TranslatedCommand(CommandAction.SetVolume(number), 0.85f, "hybrid-context-v4")
                    is CommandAction.SetBrightness, is CommandAction.AdjustBrightness ->
                        TranslatedCommand(CommandAction.SetBrightness(number), 0.85f, "hybrid-context-v4")
                    else -> null
                }
            }
        }

        return null
    }

    /**
     * Scores how relevant a stored context entry is to [queryText] (0.0f..1.0f), combining recency and keyword match.
     */
    fun scoreRelevance(entry: ContextHistoryEntry, queryText: String): Float {
        val now = timeProvider.nowEpochMs()
        val ageMs = (now - entry.recordedAtEpochMs).coerceAtLeast(0L)
        if (ageMs > contextTtlMs) return 0f
        val recencyScore = (1f - (ageMs.toFloat() / contextTtlMs.coerceAtLeast(1L).toFloat())).coerceIn(0f, 1f)
        val q = queryText.lowercase(Locale.ROOT)
        val actionHint = entry.action.actionName.lowercase(Locale.ROOT).replace('_', ' ')
        val keywordBoost = if (actionHint.split(' ').any { it.length >= 3 && it in q }) 0.35f else 0f
        return (recencyScore * 0.65f + keywordBoost).coerceIn(0f, 1f)
    }

    /**
     * Detects whether [candidate] directly contradicts the unexpired last action in [sessionId]
     * (e.g., turning flashlight off immediately after turning it on).
     */
    fun detectConflict(candidate: CommandAction, sessionId: String = DEFAULT_SESSION_ID): String? {
        val last = snapshotLastAction(sessionId) ?: return null
        return when {
            last is CommandAction.SetWifi && candidate is CommandAction.SetWifi && last.enabled != candidate.enabled ->
                "Conflicts with recent Wi-Fi ${if (last.enabled) "ON" else "OFF"} state."
            last is CommandAction.SetBluetooth && candidate is CommandAction.SetBluetooth && last.enabled != candidate.enabled ->
                "Conflicts with recent Bluetooth ${if (last.enabled) "ON" else "OFF"} state."
            last is CommandAction.SetFlashlight && candidate is CommandAction.SetFlashlight && last.enabled != candidate.enabled ->
                "Conflicts with recent Flashlight ${if (last.enabled) "ON" else "OFF"} state."
            last is CommandAction.SetDeviceMode && candidate is CommandAction.SetDeviceMode &&
                last.mode == candidate.mode && last.enabled != candidate.enabled ->
                "Conflicts with recent ${last.mode.label} ${if (last.enabled) "ON" else "OFF"} command."
            else -> null
        }
    }

    fun snapshotLastAction(): CommandAction? = snapshotLastAction(DEFAULT_SESSION_ID)

    fun snapshotLastAction(sessionId: String): CommandAction? = synchronized(lock) {
        if (!memoryEnabledFlag) return null
        val queue = sessions[normalizeSessionId(sessionId)] ?: return null
        pruneExpiredLocked(queue, timeProvider.nowEpochMs())
        queue.lastOrNull()?.action
    }

    fun snapshotHistory(): List<ContextHistoryEntry> = snapshotHistory(DEFAULT_SESSION_ID)

    fun snapshotHistory(sessionId: String): List<ContextHistoryEntry> = synchronized(lock) {
        if (!memoryEnabledFlag) return emptyList()
        val queue = sessions[normalizeSessionId(sessionId)] ?: return emptyList()
        pruneExpiredLocked(queue, timeProvider.nowEpochMs())
        queue.toList()
    }

    fun inspectMemory(sessionId: String = DEFAULT_SESSION_ID): MemoryInspectionSnapshot = synchronized(lock) {
        val safeSession = normalizeSessionId(sessionId)
        val queue = sessions[safeSession]
        if (queue != null) pruneExpiredLocked(queue, timeProvider.nowEpochMs())
        val entries = if (memoryEnabledFlag) queue?.toList().orEmpty() else emptyList()
        MemoryInspectionSnapshot(
            sessionId = safeSession,
            memoryEnabled = memoryEnabledFlag,
            ttlMs = contextTtlMs,
            activeEntryCount = entries.size,
            totalSessionCount = sessions.size,
            lastActionName = entries.lastOrNull()?.action?.actionName,
            entries = entries,
        )
    }

    /**
     * Exports safe, non-secret context entries as JSON for optional persistence.
     */
    fun exportSnapshotJson(): String = synchronized(lock) {
        val now = timeProvider.nowEpochMs()
        val persisted = mutableListOf<PersistedContextEntry>()
        for ((sessId, queue) in sessions) {
            pruneExpiredLocked(queue, now)
            for (entry in queue) {
                encodeAction(entry.action)?.let { (kind, value) ->
                    persisted += PersistedContextEntry(
                        kind = kind,
                        value = value,
                        recordedAtEpochMs = entry.recordedAtEpochMs,
                        sessionId = sessId,
                        taskId = entry.taskId,
                    )
                }
            }
        }
        json.encodeToString(
            PersistedContextBundle(
                version = 1,
                memoryEnabled = memoryEnabledFlag,
                entries = persisted,
            ),
        )
    }

    /**
     * Safely restores persisted context entries; returns `false` and clears corrupted payloads cleanly.
     */
    fun restoreSnapshotJson(rawJson: String): Boolean = synchronized(lock) {
        val bundle = runCatching {
            json.decodeFromString<PersistedContextBundle>(rawJson)
        }.getOrNull() ?: run {
            clearAllLocked()
            return false
        }
        clearAllLocked()
        memoryEnabledFlag = bundle.memoryEnabled
        if (!bundle.memoryEnabled) return true

        val now = timeProvider.nowEpochMs()
        for (item in bundle.entries) {
            val age = now - item.recordedAtEpochMs
            if (age < 0L || age > contextTtlMs) continue
            val decoded = decodeAction(item.kind, item.value) ?: continue
            val safeSession = normalizeSessionId(item.sessionId)
            val queue = sessions.getOrPut(safeSession) { ArrayDeque() }
            queue.addLast(
                ContextHistoryEntry(
                    action = decoded,
                    recordedAtEpochMs = item.recordedAtEpochMs,
                    sessionId = safeSession,
                    taskId = item.taskId,
                ),
            )
            while (queue.size > MAX_HISTORY_ENTRIES) {
                queue.removeFirst()
            }
        }
        return true
    }

    fun clear() {
        synchronized(lock) { clearAllLocked() }
    }

    fun clear(sessionId: String) {
        synchronized(lock) { clearSessionLocked(normalizeSessionId(sessionId)) }
    }

    private fun pruneExpiredLocked(queue: ArrayDeque<ContextHistoryEntry>, nowMs: Long) {
        while (queue.isNotEmpty()) {
            val ageMs = nowMs - queue.first().recordedAtEpochMs
            if (ageMs < 0L || ageMs > contextTtlMs) {
                queue.removeFirst()
            } else {
                break
            }
        }
    }

    private fun clearSessionLocked(sessionId: String) {
        sessions.remove(sessionId)
    }

    private fun clearAllLocked() {
        sessions.clear()
    }

    private fun normalizeSessionId(raw: String): String =
        raw.trim().ifEmpty { DEFAULT_SESSION_ID }.take(64)

    private fun encodeAction(action: CommandAction): Pair<String, String>? = when (action) {
        is CommandAction.SetVolume -> "SET_VOLUME" to action.percent.toString()
        is CommandAction.AdjustVolume -> "ADJUST_VOLUME" to action.direction.name
        is CommandAction.SetBrightness -> "SET_BRIGHTNESS" to action.percent.toString()
        is CommandAction.AdjustBrightness -> "ADJUST_BRIGHTNESS" to action.direction.name
        is CommandAction.SetWifi -> "SET_WIFI" to action.enabled.toString()
        is CommandAction.SetBluetooth -> "SET_BLUETOOTH" to action.enabled.toString()
        is CommandAction.SetFlashlight -> "SET_FLASHLIGHT" to action.enabled.toString()
        is CommandAction.SetAutoRotation -> "SET_AUTO_ROTATION" to action.enabled.toString()
        is CommandAction.SetDeviceMode -> "SET_DEVICE_MODE" to "${action.mode.name}:${action.enabled}"
        is CommandAction.MediaControl -> "MEDIA_CONTROL" to action.command.name
        is CommandAction.OpenApp -> "OPEN_APP" to action.appQuery.take(64)
        else -> null
    }

    private fun decodeAction(kind: String, value: String): CommandAction? = runCatching {
        when (kind) {
            "SET_VOLUME" -> CommandAction.SetVolume(value.toInt().coerceIn(0, 100))
            "ADJUST_VOLUME" -> CommandAction.AdjustVolume(VolumeDirection.valueOf(value))
            "SET_BRIGHTNESS" -> CommandAction.SetBrightness(value.toInt().coerceIn(0, 100))
            "ADJUST_BRIGHTNESS" -> CommandAction.AdjustBrightness(VolumeDirection.valueOf(value))
            "SET_WIFI" -> CommandAction.SetWifi(value.toBooleanStrict())
            "SET_BLUETOOTH" -> CommandAction.SetBluetooth(value.toBooleanStrict())
            "SET_FLASHLIGHT" -> CommandAction.SetFlashlight(value.toBooleanStrict())
            "SET_AUTO_ROTATION" -> CommandAction.SetAutoRotation(value.toBooleanStrict())
            "SET_DEVICE_MODE" -> {
                val (m, e) = value.split(":")
                CommandAction.SetDeviceMode(DeviceMode.valueOf(m), e.toBooleanStrict())
            }
            "MEDIA_CONTROL" -> CommandAction.MediaControl(MediaControlCommand.valueOf(value))
            "OPEN_APP" -> value.takeIf { it.isNotBlank() }?.let { CommandAction.OpenApp(it.take(64)) }
            else -> null
        }
    }.getOrNull()

    companion object {
        const val DEFAULT_CONTEXT_TTL_MS = 120_000L
        const val MAX_HISTORY_ENTRIES = 10
        const val MAX_SESSIONS = 8
        const val DEFAULT_SESSION_ID = "default"

        private val PUNCT_REGEX = Regex("""[.,!?;:%]+""")
        private val SPACE_REGEX = Regex("""\s+""")
        private val NUMBER_ONLY_REGEX = Regex("""\b(\d{1,3})\b""")
        private val CORRECTION_PREFIXES = setOf("na", "nah", "no", "nope", "actually", "sorry", "না")
        private val FOLLOW_UP_CUES = setOf("aro", "aaro", "ektu", "more", "little", "bit", "it", "আরো", "একটু")
        private val INCREASE_WORDS = setOf("barao", "bara", "up", "higher", "louder", "brighter", "বাড়াও", "বাড়াও")
        private val DECREASE_WORDS = setOf("komao", "koma", "down", "lower", "quieter", "dim", "dimmer", "কমাও")
    }
}
