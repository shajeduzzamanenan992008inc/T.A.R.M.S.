package com.tarms.app.command

import com.tarms.app.security.validation.SecurityValidator
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Strict validator enforcing owner Chat ID authorization, secret-leak prevention, duplicate
 * command/update suppression, parameter bounds, and privacy boundaries prior to execution.
 */
@Singleton
class CommandValidator @Inject constructor(
    private val securityValidator: SecurityValidator,
) {
    private val seenLock = Any()
    private val seenCommandIds = LinkedHashSet<String>()
    private val seenUpdateIds = LinkedHashSet<Long>()

    /**
     * Runs strictly BEFORE invoking [CommandTranslator] so unauthorized senders, replays,
     * and bot-token-containing messages never reach command translation.
     */
    fun authorizeSender(
        command: IncomingTelegramCommand,
        authorizedChatId: String,
        isTelegramConnected: Boolean,
    ): CommandValidationResult {
        if (!isTelegramConnected || authorizedChatId.isBlank()) {
            return CommandValidationResult.Unauthorized("Telegram bot is not connected.")
        }
        if (command.senderChatId.trim() != authorizedChatId.trim()) {
            return CommandValidationResult.Unauthorized("Sender Chat ID does not match the configured owner chat.")
        }
        if (securityValidator.containsProhibitedBotTokenPattern(command.text)) {
            return CommandValidationResult.Prohibited(
                category = "SECRET_PATTERN",
                reason = "Command rejected because it contains a bot token pattern.",
            )
        }
        if (command.commandId.isBlank()) {
            return CommandValidationResult.Invalid("Missing unique command ID.")
        }
        if (isDuplicate(command.commandId, command.telegramUpdateId)) {
            return CommandValidationResult.Duplicate("Duplicate command ignored to prevent repeat execution.")
        }
        return CommandValidationResult.Valid
    }

    /**
     * Validates the structured [TranslatedCommand] after sender authorization succeeds.
     */
    fun validateAction(translated: TranslatedCommand): CommandValidationResult {
        return when (val action = translated.action) {
            is CommandAction.Prohibited -> CommandValidationResult.Prohibited(
                category = action.category,
                reason = "Blocked: T.A.R.M.S. never accesses ${action.category}.",
            )
            is CommandAction.SetVolume -> {
                if (action.percent !in 0..100) {
                    CommandValidationResult.Invalid("Volume percentage must be between 0 and 100.")
                } else {
                    CommandValidationResult.Valid
                }
            }
            is CommandAction.SetStreamVolume -> {
                if (action.percent !in 0..100) {
                    CommandValidationResult.Invalid("${action.stream.label} volume percentage must be between 0 and 100.")
                } else {
                    CommandValidationResult.Valid
                }
            }
            is CommandAction.SetBrightness -> {
                if (action.percent !in 0..100) {
                    CommandValidationResult.Invalid("Brightness percentage must be between 0 and 100.")
                } else {
                    CommandValidationResult.Valid
                }
            }
            is CommandAction.SetScreenTimeout -> {
                if (action.seconds !in MIN_SCREEN_TIMEOUT_SECONDS..MAX_SCREEN_TIMEOUT_SECONDS) {
                    CommandValidationResult.Invalid(
                        "Screen timeout must be between $MIN_SCREEN_TIMEOUT_SECONDS and $MAX_SCREEN_TIMEOUT_SECONDS seconds.",
                    )
                } else {
                    CommandValidationResult.Valid
                }
            }
            is CommandAction.OpenApp -> validateAppQuery(action.appQuery)
            is CommandAction.OpenAppDetails -> validateAppQuery(action.appQuery)
            is CommandAction.OpenAppPermissions -> validateAppQuery(action.appQuery)
            is CommandAction.SearchApps -> validateAppQuery(action.appQuery)
            is CommandAction.OpenPlayStore -> {
                if (action.appQuery.isBlank()) CommandValidationResult.Valid else validateAppQuery(action.appQuery)
            }
            is CommandAction.RequestUninstallApp -> validateAppQuery(action.appQuery)
            is CommandAction.GestureTap -> {
                if (action.x !in 0..MAX_COORDINATE || action.y !in 0..MAX_COORDINATE) {
                    CommandValidationResult.Invalid("Tap coordinates must be between 0 and $MAX_COORDINATE.")
                } else {
                    CommandValidationResult.Valid
                }
            }
            is CommandAction.GestureLongPress -> {
                when {
                    action.x !in 0..MAX_COORDINATE || action.y !in 0..MAX_COORDINATE ->
                        CommandValidationResult.Invalid("Long-press coordinates must be between 0 and $MAX_COORDINATE.")
                    action.durationMs !in MIN_LONG_PRESS_MS..MAX_GESTURE_DURATION_MS ->
                        CommandValidationResult.Invalid("Long-press duration must be between ${MIN_LONG_PRESS_MS}ms and ${MAX_GESTURE_DURATION_MS}ms.")
                    else -> CommandValidationResult.Valid
                }
            }
            is CommandAction.GestureSwipe -> {
                when {
                    action.x1 !in 0..MAX_COORDINATE || action.y1 !in 0..MAX_COORDINATE ||
                        action.x2 !in 0..MAX_COORDINATE || action.y2 !in 0..MAX_COORDINATE ->
                        CommandValidationResult.Invalid("Swipe coordinates must be between 0 and $MAX_COORDINATE.")
                    action.durationMs !in MIN_SWIPE_DURATION_MS..MAX_GESTURE_DURATION_MS ->
                        CommandValidationResult.Invalid("Swipe duration must be between ${MIN_SWIPE_DURATION_MS}ms and ${MAX_GESTURE_DURATION_MS}ms.")
                    else -> CommandValidationResult.Valid
                }
            }
            else -> CommandValidationResult.Valid
        }
    }

    fun validate(
        command: IncomingTelegramCommand,
        translated: TranslatedCommand,
        authorizedChatId: String,
        isTelegramConnected: Boolean,
    ): CommandValidationResult {
        val auth = authorizeSender(command, authorizedChatId, isTelegramConnected)
        if (auth !is CommandValidationResult.Valid) return auth
        return validateAction(translated)
    }

    private fun validateAppQuery(raw: String): CommandValidationResult {
        val safe = raw.trim()
        return if (safe.isEmpty() || safe.length > 40 || !APP_QUERY_REGEX.matches(safe)) {
            CommandValidationResult.Invalid("Invalid app name.")
        } else {
            CommandValidationResult.Valid
        }
    }

    fun hydrateProcessedIds(commandIds: Collection<String>, updateIds: Collection<Long>) {
        synchronized(seenLock) {
            commandIds.forEach { id ->
                if (id.isNotBlank()) seenCommandIds.add(id)
            }
            while (seenCommandIds.size > MAX_REMEMBERED_IDS) {
                val first = seenCommandIds.iterator().next()
                seenCommandIds.remove(first)
            }
            updateIds.forEach { uid ->
                seenUpdateIds.add(uid)
            }
            while (seenUpdateIds.size > MAX_REMEMBERED_IDS) {
                val first = seenUpdateIds.iterator().next()
                seenUpdateIds.remove(first)
            }
        }
    }

    fun markProcessed(commandId: String, telegramUpdateId: Long?) {
        synchronized(seenLock) {
            seenCommandIds.add(commandId)
            while (seenCommandIds.size > MAX_REMEMBERED_IDS) {
                val first = seenCommandIds.iterator().next()
                seenCommandIds.remove(first)
            }
            if (telegramUpdateId != null) {
                seenUpdateIds.add(telegramUpdateId)
                while (seenUpdateIds.size > MAX_REMEMBERED_IDS) {
                    val first = seenUpdateIds.iterator().next()
                    seenUpdateIds.remove(first)
                }
            }
        }
    }

    fun isDuplicate(commandId: String, telegramUpdateId: Long?): Boolean = synchronized(seenLock) {
        commandId in seenCommandIds || (telegramUpdateId != null && telegramUpdateId in seenUpdateIds)
    }

    fun resetDedupeForTest() {
        synchronized(seenLock) {
            seenCommandIds.clear()
            seenUpdateIds.clear()
        }
    }

    private companion object {
        const val MAX_REMEMBERED_IDS = 512
        const val MAX_COORDINATE = 10_000
        const val MIN_SWIPE_DURATION_MS = 50L
        const val MIN_LONG_PRESS_MS = 250L
        const val MAX_GESTURE_DURATION_MS = 5_000L
        const val MIN_SCREEN_TIMEOUT_SECONDS = 15
        const val MAX_SCREEN_TIMEOUT_SECONDS = 1800
        val APP_QUERY_REGEX = Regex("""^[\p{L}\p{N} ._-]+$""")
    }
}
