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
    private val inFlightCommandIds = HashSet<String>()
    private val inFlightUpdateIds = HashSet<Long>()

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
        if (!constantTimeEquals(command.senderChatId.trim(), authorizedChatId.trim())) {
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
            is CommandAction.OpenAppAndSearch -> {
                val appCheck = validateAppQuery(action.appQuery)
                if (appCheck !is CommandValidationResult.Valid) {
                    appCheck
                } else {
                    val q = action.searchQuery.trim()
                    when {
                        q.isEmpty() -> CommandValidationResult.Invalid("Search query cannot be empty.")
                        q.length > MAX_SEARCH_QUERY_LENGTH ->
                            CommandValidationResult.Invalid("Search query must be $MAX_SEARCH_QUERY_LENGTH characters or fewer.")
                        securityValidator.containsProhibitedBotTokenPattern(q) ->
                            CommandValidationResult.Prohibited("SECRET_PATTERN", "Search query contains a bot token pattern.")
                        else -> CommandValidationResult.Valid
                    }
                }
            }
            is CommandAction.OpenUrl -> validateSafeWebUrl(action.url)
            is CommandAction.MediaControl -> CommandValidationResult.Valid
            is CommandAction.SocialPlatformAction -> {
                val urlCheck = action.targetUrl?.let { validateSafeWebUrl(it) }
                if (urlCheck != null && urlCheck !is CommandValidationResult.Valid) {
                    urlCheck
                } else {
                    val comment = action.commentText?.trim()
                    val query = action.targetQuery?.trim()
                    when {
                        action.action == SocialActionType.COMMENT && comment.isNullOrEmpty() ->
                            CommandValidationResult.Invalid("Comment text cannot be empty.")
                        comment != null && comment.length > MAX_COMMENT_LENGTH ->
                            CommandValidationResult.Invalid("Comment text must be $MAX_COMMENT_LENGTH characters or fewer.")
                        comment != null && securityValidator.containsProhibitedBotTokenPattern(comment) ->
                            CommandValidationResult.Prohibited("SECRET_PATTERN", "Comment text contains a bot token pattern.")
                        query != null && query.length > MAX_SEARCH_QUERY_LENGTH ->
                            CommandValidationResult.Invalid("Target channel or query must be $MAX_SEARCH_QUERY_LENGTH characters or fewer.")
                        query != null && securityValidator.containsProhibitedBotTokenPattern(query) ->
                            CommandValidationResult.Prohibited("SECRET_PATTERN", "Target channel contains a bot token pattern.")
                        else -> CommandValidationResult.Valid
                    }
                }
            }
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
            is CommandAction.MakePhoneCall -> {
                if (!com.tarms.app.control.controllers.PhoneCallController.STRICT_PHONE_REGEX.matches(action.phoneNumber)) {
                    CommandValidationResult.Invalid("Invalid phone number format. Use 3–15 digits with an optional leading '+'.")
                } else {
                    CommandValidationResult.Valid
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

    fun reserveInFlight(commandId: String, telegramUpdateId: Long?): Boolean = synchronized(seenLock) {
        if (commandId in seenCommandIds || (telegramUpdateId != null && telegramUpdateId in seenUpdateIds)) {
            return@synchronized false
        }
        if (commandId in inFlightCommandIds || (telegramUpdateId != null && telegramUpdateId in inFlightUpdateIds)) {
            return@synchronized false
        }
        inFlightCommandIds.add(commandId)
        if (telegramUpdateId != null) {
            inFlightUpdateIds.add(telegramUpdateId)
        }
        true
    }

    fun releaseInFlight(commandId: String, telegramUpdateId: Long?) {
        synchronized(seenLock) {
            inFlightCommandIds.remove(commandId)
            if (telegramUpdateId != null) {
                inFlightUpdateIds.remove(telegramUpdateId)
            }
        }
    }

    fun isDuplicate(commandId: String, telegramUpdateId: Long?): Boolean = synchronized(seenLock) {
        commandId in seenCommandIds ||
            (telegramUpdateId != null && telegramUpdateId in seenUpdateIds) ||
            commandId in inFlightCommandIds ||
            (telegramUpdateId != null && telegramUpdateId in inFlightUpdateIds)
    }

    fun resetDedupeForTest() {
        synchronized(seenLock) {
            seenCommandIds.clear()
            seenUpdateIds.clear()
            inFlightCommandIds.clear()
            inFlightUpdateIds.clear()
        }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.isEmpty() || b.isEmpty()) return false
        return java.security.MessageDigest.isEqual(
            a.toByteArray(Charsets.UTF_8),
            b.toByteArray(Charsets.UTF_8),
        )
    }

    private fun validateSafeWebUrl(rawUrl: String): CommandValidationResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return CommandValidationResult.Invalid("URL cannot be empty.")
        }
        if (trimmed.length > MAX_URL_LENGTH) {
            return CommandValidationResult.Invalid("URL must be $MAX_URL_LENGTH characters or fewer.")
        }
        if (trimmed.any { it.isWhitespace() || it.code < 0x20 }) {
            return CommandValidationResult.Invalid("URL contains invalid whitespace or control characters.")
        }
        if (securityValidator.containsProhibitedBotTokenPattern(trimmed)) {
            return CommandValidationResult.Prohibited("SECRET_PATTERN", "URL contains a bot token pattern.")
        }
        val uri = runCatching { java.net.URI(trimmed) }.getOrNull()
            ?: return CommandValidationResult.Invalid("URL format is invalid.")
        val scheme = uri.scheme?.lowercase(java.util.Locale.ROOT)
        if (scheme != "http" && scheme != "https") {
            return CommandValidationResult.Prohibited("UNSAFE_URL_SCHEME", "Only http:// and https:// links are allowed.")
        }
        val host = uri.host
        if (host.isNullOrBlank() || !host.contains('.')) {
            return CommandValidationResult.Invalid("URL must contain a valid domain name.")
        }
        return CommandValidationResult.Valid
    }

    private companion object {
        const val MAX_REMEMBERED_IDS = 512
        const val MAX_COORDINATE = 10_000
        const val MIN_SWIPE_DURATION_MS = 50L
        const val MIN_LONG_PRESS_MS = 250L
        const val MAX_GESTURE_DURATION_MS = 5_000L
        const val MIN_SCREEN_TIMEOUT_SECONDS = 15
        const val MAX_SCREEN_TIMEOUT_SECONDS = 1800
        const val MAX_SEARCH_QUERY_LENGTH = 120
        const val MAX_URL_LENGTH = 1024
        const val MAX_COMMENT_LENGTH = 500
        val APP_QUERY_REGEX = Regex("""^[\p{L}\p{N} ._-]+$""")
    }
}
