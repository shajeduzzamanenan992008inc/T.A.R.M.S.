package com.tarms.app.command

import com.tarms.app.security.validation.SecurityValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenAppAndSearchTest {

    private val translator = LocalNaturalLanguageCommandTranslator()
    private val validator = CommandValidator(SecurityValidator())

    @Test
    fun `translates English Bangla and Banglish open app and search commands`() {
        assertEquals(
            CommandAction.OpenAppAndSearch("youtube", "funny video"),
            translator.translate("youtube e funny video search koro").action,
        )
        assertEquals(
            CommandAction.OpenAppAndSearch("youtube", "lofi music"),
            translator.translate("search lofi music on youtube").action,
        )
        assertEquals(
            CommandAction.OpenAppAndSearch("daraz", "phone"),
            translator.translate("daraz open kore phone search koro").action,
        )
        assertEquals(
            CommandAction.OpenAppAndSearch("youtube", "cricket"),
            translator.translate("youtube search cricket").action,
        )
        assertEquals(
            CommandAction.OpenAppAndSearch("youtube", "গান"),
            translator.translate("ইউটিউবে গান সার্চ করো").action,
        )
        assertEquals(
            CommandAction.OpenAppAndSearch("chrome", "weather"),
            translator.translate("chrome e weather scarch koro").action,
        )
        assertEquals(
            CommandAction.OpenAppAndSearch("maps", "dhaka"),
            translator.translate("maps e dhaka search koro").action,
        )
        assertEquals(
            CommandAction.OpenAppAndSearch("mybank", "help"),
            translator.translate("mybank open kore help search koro").action,
        )
    }

    @Test
    fun `validates app query length bounds and bot token rejection`() {
        val valid = validator.validateAction(
            TranslatedCommand(CommandAction.OpenAppAndSearch("youtube", "lofi music"), 0.94f),
        )
        assertTrue(valid is CommandValidationResult.Valid)

        val blankQuery = validator.validateAction(
            TranslatedCommand(CommandAction.OpenAppAndSearch("youtube", "   "), 0.94f),
        )
        assertTrue(blankQuery is CommandValidationResult.Invalid)

        val tooLong = validator.validateAction(
            TranslatedCommand(CommandAction.OpenAppAndSearch("youtube", "a".repeat(121)), 0.94f),
        )
        assertTrue(tooLong is CommandValidationResult.Invalid)

        val syntheticTokenPattern = "1234567:" + "A".repeat(25)
        val secretQuery = validator.validateAction(
            TranslatedCommand(CommandAction.OpenAppAndSearch("youtube", syntheticTokenPattern), 0.94f),
        )
        assertTrue(secretQuery is CommandValidationResult.Prohibited)
        assertEquals("SECRET_PATTERN", (secretQuery as CommandValidationResult.Prohibited).category)
    }

    @Test
    fun `structured json projection includes intent app and query`() {
        val translated = translator.translate("youtube e funny video search koro")
        val json = translated.toStructuredJson()
        assertTrue(json.contains("\"intent\":\"OPEN_APP_AND_SEARCH\""))
        assertTrue(json.contains("\"app\":\"youtube\""))
        assertTrue(json.contains("\"query\":\"funny video\""))
    }

    @Test
    fun `preserves legacy search apps and play store commands`() {
        val searchApps = translator.translate("search whatsapp").action
        assertTrue(searchApps is CommandAction.SearchApps || searchApps is CommandAction.OpenPlayStore)

        val installPlayStore = translator.translate("play store e whatsapp install").action
        assertTrue(installPlayStore is CommandAction.OpenPlayStore)

        val openYoutube = translator.translate("open youtube").action
        assertEquals(CommandAction.OpenApp("youtube"), openYoutube)

        val gallerySearch = translator.translate("gallery e photo search koro").action
        assertTrue(gallerySearch is CommandAction.Prohibited)

        val personalQuery = translator.translate("youtube e my photos search koro").action
        assertTrue(personalQuery is CommandAction.Prohibited)
    }
}
