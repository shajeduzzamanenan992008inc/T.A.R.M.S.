package com.tarms.app.intelligence

import com.tarms.app.command.CommandAction
import com.tarms.app.command.TranslatedCommand
import com.tarms.app.command.VolumeDirection
import com.tarms.app.core.common.TimeProvider
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Minimal, time-limited, command-only conversation context tracker.
 *
 * Privacy guarantee:
 * - Stores ONLY the most recent structured [CommandAction] and timestamp.
 * - Never stores private phone data, raw chats, contacts, SMS, or diagnostics.
 * - Automatically expires after [contextTtlMs] (default 2 minutes).
 * - Immediately cleared on ambiguity, emergency stop, or disconnect.
 */
@Singleton
class ConversationContextTracker @Inject constructor(
    private val timeProvider: TimeProvider,
) {
    private val lock = Any()
    private var lastAction: CommandAction? = null
    private var lastUpdatedAtMs: Long = 0L

    var contextTtlMs: Long = DEFAULT_CONTEXT_TTL_MS

    /**
     * Records an executed eligible command to support short follow-ups.
     */
    fun recordAction(action: CommandAction) {
        synchronized(lock) {
            when (action) {
                CommandAction.EmergencyStop,
                CommandAction.Disconnect,
                is CommandAction.Ambiguous,
                is CommandAction.Unknown,
                is CommandAction.Prohibited,
                -> {
                    clearLocked()
                }
                is CommandAction.OpenApp,
                is CommandAction.SetVolume,
                is CommandAction.AdjustVolume,
                is CommandAction.SetBrightness,
                is CommandAction.AdjustBrightness,
                is CommandAction.SetWifi,
                is CommandAction.SetBluetooth,
                is CommandAction.SetFlashlight,
                is CommandAction.SetAutoRotation,
                -> {
                    lastAction = action
                    lastUpdatedAtMs = timeProvider.nowEpochMs()
                }
                else -> Unit
            }
        }
    }

    /**
     * Attempts to resolve a short contextual follow-up phrase using the unexpired previous action.
     * Returns `null` if no context exists, context expired, or the text is not a follow-up.
     */
    fun resolveFollowUp(rawText: String, baseTranslation: TranslatedCommand? = null): TranslatedCommand? {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return null

        val prev = synchronized(lock) {
            val current = lastAction ?: return null
            val ageMs = timeProvider.nowEpochMs() - lastUpdatedAtMs
            if (ageMs < 0L || ageMs > contextTtlMs) {
                clearLocked()
                return null
            }
            current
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
            clear()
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

        // 3. Bare toggle flip follow-up: "off koro" / "on koro" right after wifi/bt/torch/rotation.
        val wantsOn = tokens.size <= 2 && tokens.any { it in setOf("on", "enable", "chalu") }
        val wantsOff = tokens.size <= 2 && tokens.any { it in setOf("off", "disable", "bondho", "bondo") }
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

    fun snapshotLastAction(): CommandAction? = synchronized(lock) {
        val current = lastAction ?: return null
        val ageMs = timeProvider.nowEpochMs() - lastUpdatedAtMs
        if (ageMs < 0L || ageMs > contextTtlMs) {
            clearLocked()
            return null
        }
        current
    }

    fun clear() {
        synchronized(lock) { clearLocked() }
    }

    private fun clearLocked() {
        lastAction = null
        lastUpdatedAtMs = 0L
    }

    companion object {
        const val DEFAULT_CONTEXT_TTL_MS = 120_000L

        private val PUNCT_REGEX = Regex("""[.,!?;:%]+""")
        private val SPACE_REGEX = Regex("""\s+""")
        private val NUMBER_ONLY_REGEX = Regex("""\b(\d{1,3})\b""")
        private val CORRECTION_PREFIXES = setOf("na", "nah", "no", "nope", "actually", "sorry", "না")
        private val FOLLOW_UP_CUES = setOf("aro", "aaro", "ektu", "more", "little", "bit", "it", "আরো", "একটু")
        private val INCREASE_WORDS = setOf("barao", "bara", "up", "higher", "louder", "brighter", "বাড়াও", "বাড়াও")
        private val DECREASE_WORDS = setOf("komao", "koma", "down", "lower", "quieter", "dim", "dimmer", "কমাও")
    }
}
