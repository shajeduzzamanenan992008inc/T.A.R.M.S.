package com.tarms.app.core.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AppConfigSecretTest {

    @Test
    fun `resolveConfiguredTelegramSecret rejects placeholder values`() {
        val result = AppConfig.resolveConfiguredTelegramSecret(
            rawToken = "YOUR_TELEGRAM_BOT_TOKEN",
            rawChatId = "YOUR_TELEGRAM_CHAT_ID",
            rawAllowedChatIds = "YOUR_TELEGRAM_ALLOWED_CHAT_IDS",
        )
        assertNull(result)
    }

    @Test
    fun `resolveConfiguredTelegramSecret rejects angle bracket and changeme placeholders`() {
        assertNull(
            AppConfig.resolveConfiguredTelegramSecret(
                rawToken = "<bot_token>",
                rawChatId = "123456789",
                rawAllowedChatIds = "",
            ),
        )
        assertNull(
            AppConfig.resolveConfiguredTelegramSecret(
                rawToken = "123456:ABC-DEF",
                rawChatId = "changeme_chat_id",
                rawAllowedChatIds = "placeholder_id",
            ),
        )
    }

    @Test
    fun `resolveConfiguredTelegramSecret strips surrounding quotes and whitespace`() {
        val result = AppConfig.resolveConfiguredTelegramSecret(
            rawToken = "  \"123456:ABC-DEF_xyz\"  ",
            rawChatId = " '987654321' ",
            rawAllowedChatIds = "",
        )
        assertNotNull(result)
        assertEquals("123456:ABC-DEF_xyz", result?.botToken)
        assertEquals("987654321", result?.chatId)
    }

    @Test
    fun `resolveConfiguredTelegramSecret falls back to first valid allowed chat id`() {
        val result = AppConfig.resolveConfiguredTelegramSecret(
            rawToken = "123456:ABC-DEF_xyz",
            rawChatId = "YOUR_TELEGRAM_CHAT_ID",
            rawAllowedChatIds = "YOUR_TELEGRAM_ALLOWED_CHAT_IDS, -1001234567890, 999888777",
        )
        assertNotNull(result)
        assertEquals("123456:ABC-DEF_xyz", result?.botToken)
        assertEquals("-1001234567890", result?.chatId)
    }

    @Test
    fun `resolveConfiguredTelegramSecret returns null when token is valid but chat id missing`() {
        val result = AppConfig.resolveConfiguredTelegramSecret(
            rawToken = "123456:ABC-DEF_xyz",
            rawChatId = "   ",
            rawAllowedChatIds = "",
        )
        assertNull(result)
    }
}
