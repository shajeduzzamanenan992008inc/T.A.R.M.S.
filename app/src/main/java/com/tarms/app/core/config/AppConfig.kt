package com.tarms.app.core.config

import com.tarms.app.BuildConfig

data class TelegramSecretCredentials(
    val botToken: String,
    val chatId: String,
)

data class AppConfig(
    val backendBaseUrl: String = BuildConfig.DEFAULT_BACKEND_URL,
    val telegramBotTokenSecret: String = BuildConfig.TELEGRAM_BOT_TOKEN,
    val telegramChatIdSecret: String = BuildConfig.TELEGRAM_CHAT_ID,
    val telegramAllowedChatIdsSecret: String = BuildConfig.TELEGRAM_ALLOWED_CHAT_IDS,
    val pairingCodeTtlMs: Long = DEFAULT_PAIRING_CODE_TTL_MS,
    val defaultSessionTimeoutMinutes: Int = DEFAULT_SESSION_TIMEOUT_MINUTES,
    val maxAuditLogEntries: Int = MAX_AUDIT_LOG_ENTRIES,
    val enforceHttpsOnly: Boolean = true,
) {
    val isBackendConfigured: Boolean
        get() = backendBaseUrl.isNotBlank()

    val isTelegramSecretConfigured: Boolean
        get() = resolveConfiguredTelegramSecret(
            rawToken = telegramBotTokenSecret,
            rawChatId = telegramChatIdSecret,
            rawAllowedChatIds = telegramAllowedChatIdsSecret,
        ) != null

    companion object {
        const val DEFAULT_PAIRING_CODE_TTL_MS: Long = 5 * 60 * 1000L
        const val DEFAULT_SESSION_TIMEOUT_MINUTES: Int = 30
        const val DEFAULT_MAX_PAIRING_ATTEMPTS: Int = 3
        const val MAX_CONSUMED_PAIRING_CODES: Int = 50
        const val DEFAULT_HEARTBEAT_INTERVAL_MS: Long = 30_000L
        const val MAX_HEARTBEAT_STALENESS_MS: Long = 120_000L
        const val MAX_AUDIT_LOG_ENTRIES: Int = 200
        const val CLIENT_PROTOCOL_VERSION: String = "1"

        private val PLACEHOLDER_PREFIX_REGEX = Regex(
            pattern = "^(changeme|replace_me|your[-_]|example|placeholder|todo|secret_here|insert_)",
            options = setOf(RegexOption.IGNORE_CASE),
        )
        private val ANGLE_BRACKET_PLACEHOLDER_REGEX = Regex("^<[^>]+>$")

        fun sanitizeSecretValue(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            val unquoted = if (trimmed.length >= 2 &&
                ((trimmed.startsWith('"') && trimmed.endsWith('"')) ||
                    (trimmed.startsWith('\'') && trimmed.endsWith('\'')))
            ) {
                trimmed.substring(1, trimmed.length - 1).trim()
            } else {
                trimmed
            }
            if (unquoted.isEmpty()) return null
            if (PLACEHOLDER_PREFIX_REGEX.containsMatchIn(unquoted)) return null
            if (ANGLE_BRACKET_PLACEHOLDER_REGEX.matches(unquoted)) return null
            return unquoted
        }

        fun resolveConfiguredTelegramSecret(
            rawToken: String = BuildConfig.TELEGRAM_BOT_TOKEN,
            rawChatId: String = BuildConfig.TELEGRAM_CHAT_ID,
            rawAllowedChatIds: String = BuildConfig.TELEGRAM_ALLOWED_CHAT_IDS,
        ): TelegramSecretCredentials? {
            val token = sanitizeSecretValue(rawToken) ?: return null
            val chatId = sanitizeSecretValue(rawChatId)
                ?: rawAllowedChatIds
                    .split(',')
                    .firstNotNullOfOrNull { sanitizeSecretValue(it) }
                ?: return null
            return TelegramSecretCredentials(botToken = token, chatId = chatId)
        }
    }
}
