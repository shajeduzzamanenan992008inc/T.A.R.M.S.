package com.tarms.app.command

import com.tarms.app.control.controllers.PhoneCallController
import com.tarms.app.control.registry.AndroidActionRegistry
import com.tarms.app.intelligence.CommandTranslationInput
import com.tarms.app.intelligence.CommandTranslationOutcome
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_END_PHONE_CALL
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_MAKE_PHONE_CALL
import com.tarms.app.security.validation.SecurityValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneCallCommandTest {

    private val localTranslator = LocalNaturalLanguageCommandTranslator()
    private val aiTranslator = OnDeviceAiCommandTranslator()
    private val registry = AndroidActionRegistry()
    private val validator = CommandValidator(SecurityValidator())

    @Test
    fun `bare phone numbers typed in Telegram translate to MakePhoneCall`() {
        assertEquals(
            CommandAction.MakePhoneCall("01712345678"),
            localTranslator.translate("01712345678").action,
        )
        assertEquals(
            CommandAction.MakePhoneCall("+8801712345678"),
            localTranslator.translate("+880 1712-345678").action,
        )
        assertEquals(
            CommandAction.MakePhoneCall("01712345678"),
            localTranslator.translate("০১৭১২৩৪৫৬৭৮").action,
        )
    }

    @Test
    fun `explicit call commands in English, Banglish, and Bangla resolve to MakePhoneCall`() {
        assertEquals(
            CommandAction.MakePhoneCall("+8801712345678"),
            localTranslator.translate("call +8801712345678").action,
        )
        assertEquals(
            CommandAction.MakePhoneCall("01712345678"),
            localTranslator.translate("01712345678 e call dao").action,
        )
        assertEquals(
            CommandAction.MakePhoneCall("01712345678"),
            localTranslator.translate("01712345678 নম্বরে কল করো").action,
        )
        assertEquals(
            CommandAction.MakePhoneCall("01712345678"),
            localTranslator.translate("dial 01712-345678").action,
        )
    }

    @Test
    fun `call end commands resolve to EndPhoneCall`() {
        val phrases = listOf(
            "call end",
            "end call",
            "hang up",
            "cut call",
            "call kato",
            "call bondho koro",
            "phone kato",
            "কল কাটো",
            "কল শেষ করো",
            "ফোন রাখো",
        )
        for (phrase in phrases) {
            assertEquals("Failed for phrase: $phrase", CommandAction.EndPhoneCall, localTranslator.translate(phrase).action)
        }
    }

    @Test
    fun `USSD codes are blocked and short numbers do not trigger calling`() {
        assertTrue(localTranslator.translate("*121#").action is CommandAction.Prohibited)
        assertTrue(localTranslator.translate("call *#06#").action is CommandAction.Prohibited)
        assertNull(PhoneCallController.extractBarePhoneNumber("50"))
        assertNull(PhoneCallController.extractBarePhoneNumber("999"))
        assertEquals(CommandAction.SetVolume(50), localTranslator.translate("volume 50%").action)
    }

    @Test
    fun `contacts and call log queries remain prohibited`() {
        assertTrue(localTranslator.translate("show contacts list").action is CommandAction.Prohibited)
        assertTrue(localTranslator.translate("call log dekhao").action is CommandAction.Prohibited)
        assertTrue(localTranslator.translate("call history check koro").action is CommandAction.Prohibited)
    }

    @Test
    fun `validator allows valid dialable number and rejects malformed numbers`() {
        assertTrue(validator.validateAction(TranslatedCommand(CommandAction.MakePhoneCall("+8801712345678"), 0.97f)) is CommandValidationResult.Valid)
        assertTrue(validator.validateAction(TranslatedCommand(CommandAction.MakePhoneCall("*121#"), 0.97f)) is CommandValidationResult.Invalid)
        assertTrue(validator.validateAction(TranslatedCommand(CommandAction.MakePhoneCall("abc12345"), 0.97f)) is CommandValidationResult.Invalid)
    }

    @Test
    fun `on-device AI translator handles bare numbers, end call, and blocks USSD`() {
        val callRes = aiTranslator.translate(
            CommandTranslationInput("+8801712345678", registry.allSchemas()),
        )
        assertTrue(callRes is CommandTranslationOutcome.Translated)
        val callCmd = (callRes as CommandTranslationOutcome.Translated).command
        assertEquals(ACTION_MAKE_PHONE_CALL, callCmd.actionId)
        assertEquals("+8801712345678", callCmd.parameters["phone_number"])

        val endRes = aiTranslator.translate(
            CommandTranslationInput("call kato", registry.allSchemas()),
        )
        assertTrue(endRes is CommandTranslationOutcome.Translated)
        assertEquals(ACTION_END_PHONE_CALL, (endRes as CommandTranslationOutcome.Translated).command.actionId)

        val ussdRes = aiTranslator.translate(
            CommandTranslationInput("*121#", registry.allSchemas()),
        )
        assertTrue(ussdRes is CommandTranslationOutcome.RejectedSecurity)
    }
}
