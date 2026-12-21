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

    fun validate(
        command: IncomingTelegramCommand,
        translated: TranslatedCommand,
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
            is CommandAction.SetBrightness -> {
                if (action.percent !in 0..100) {
                    CommandValidationResult.Invalid("Brightness percentage must be between 0 and 100.")
                } else {
                    CommandValidationResult.Valid
                }
            }
            is CommandAction.OpenApp -> {
                val safe = action.appQuery.trim()
                if (safe.isEmpty() || safe.length > 40 || !APP_QUERY_REGEX.matches(safe)) {
                    CommandValidationResult.Invalid("Invalid app name.")
                } else {
                    CommandValidationResult.Valid
                }
            }
            else -> CommandValidationResult.Valid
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
        val APP_QUERY_REGEX = Regex("""^[\p{L}\p{N} ._-]+$""")
    }
}
