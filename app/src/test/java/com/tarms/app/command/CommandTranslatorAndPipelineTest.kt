package com.tarms.app.command

import com.tarms.app.core.common.TimeProvider
import com.tarms.app.security.validation.SecurityValidator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CommandTranslatorAndPipelineTest {

    private lateinit var translator: LocalNaturalLanguageCommandTranslator
    private lateinit var validator: CommandValidator
    private lateinit var securityValidator: SecurityValidator
    private val fakeClock = object : TimeProvider {
        var now = 1_700_000_000_000L
        override fun nowEpochMs(): Long = now
    }

    @Before
    fun setUp() {
        translator = LocalNaturalLanguageCommandTranslator()
        securityValidator = SecurityValidator()
        validator = CommandValidator(securityValidator)
    }

    @Test
    fun `translates English, Banglish, and Bangla script Bluetooth commands`() {
        assertEquals(CommandAction.SetBluetooth(true), translator.translate("Bluetooth on koro.").action)
        assertEquals(CommandAction.SetBluetooth(true), translator.translate("Bluetooth chalu kore dao.").action)
        assertEquals(CommandAction.SetBluetooth(true), translator.translate("Turn on Bluetooth.").action)
        assertEquals(CommandAction.SetBluetooth(true), translator.translate("ব্লুটুথ চালু করো").action)
        assertEquals(CommandAction.SetBluetooth(false), translator.translate("Bluetooth off koro").action)
        assertEquals(CommandAction.OpenBluetoothSettings, translator.translate("Bluetooth settings open koro").action)
    }

    @Test
    fun `translates Wi-Fi, volume, brightness, and Bangla numerals`() {
        assertEquals(CommandAction.OpenWifiSettings, translator.translate("Wi-Fi settings open koro.").action)
        assertEquals(CommandAction.SetWifi(false), translator.translate("Turn off Wi-Fi").action)
        assertEquals(CommandAction.SetVolume(50), translator.translate("Volume 50% koro.").action)
        assertEquals(CommandAction.SetVolume(50), translator.translate("ভলিউম ৫০%").action)
        assertEquals(CommandAction.AdjustVolume(VolumeDirection.MUTE), translator.translate("Volume mute koro").action)
        assertEquals(CommandAction.SetBrightness(80), translator.translate("Brightness 80% koro.").action)
        assertEquals(CommandAction.SetBrightness(80), translator.translate("আলো ৮০%").action)
    }

    @Test
    fun `tolerates common spelling mistakes via fuzzy matching`() {
        assertEquals(CommandAction.SetBluetooth(true), translator.translate("blutooth on koro").action)
        assertEquals(CommandAction.SetBrightness(70), translator.translate("britness 70%").action)
        assertEquals(CommandAction.SetVolume(40), translator.translate("volum 40%").action)
        assertEquals(CommandAction.OpenSettings(SettingsSection.GENERAL), translator.translate("open setings").action)
    }

    @Test
    fun `translates app launch, lock, screen share, navigation, and diagnostics`() {
        assertEquals(CommandAction.OpenApp("youtube"), translator.translate("YouTube open koro.").action)
        assertEquals(CommandAction.OpenApp("youtube"), translator.translate("ইউটিউব খোলো").action)
        assertEquals(CommandAction.LockDevice, translator.translate("Phone lock koro.").action)
        assertEquals(CommandAction.LockDevice, translator.translate("ফোন লক করো").action)
        assertEquals(CommandAction.StartScreenShare, translator.translate("Screen share start koro.").action)
        assertEquals(CommandAction.StopScreenShare, translator.translate("Screen share stop koro.").action)
        assertEquals(CommandAction.ListInstalledApps, translator.translate("Installed apps show koro.").action)
        assertEquals(CommandAction.CheckStorage, translator.translate("Phone storage check koro.").action)
        assertEquals(CommandAction.CheckBattery, translator.translate("Battery status check").action)
        assertEquals(CommandAction.NavigateBack, translator.translate("Back").action)
        assertEquals(CommandAction.NavigateHome, translator.translate("Home").action)
        assertEquals(CommandAction.FileOperationUnsupported, translator.translate("Open my files folder").action)
    }

    @Test
    fun `blocks prohibited private data categories immediately`() {
        val blockedInputs = listOf(
            "read my SMS",
            "show contacts list",
            "call log dekhao",
            "send gallery photos",
            "get GPS location",
            "open camera",
            "record microphone",
            "take screenshot",
            "read screen contents",
            "open personal files",
        )
        blockedInputs.forEach { input ->
            val action = translator.translate(input).action
            assertTrue("Expected Prohibited for '$input', got $action", action is CommandAction.Prohibited)
        }
    }

    @Test
    fun `validator rejects negative and out-of-range percentages`() {
        val negVol = translator.translate("Volume -10% koro.")
        assertEquals(CommandAction.SetVolume(-10), negVol.action)
        val negResult = validator.validate(
            command = IncomingTelegramCommand("c-neg", 1L, "12345", "Volume -10% koro.", fakeClock.now),
            translated = negVol,
            authorizedChatId = "12345",
            isTelegramConnected = true,
        )
        assertTrue(negResult is CommandValidationResult.Invalid)

        val overBright = translator.translate("Brightness 150%")
        val overResult = validator.validate(
            command = IncomingTelegramCommand("c-over", 2L, "12345", "Brightness 150%", fakeClock.now),
            translated = overBright,
            authorizedChatId = "12345",
            isTelegramConnected = true,
        )
        assertTrue(overResult is CommandValidationResult.Invalid)
    }

    @Test
    fun `pipeline tracks exact lifecycle states, enforces deduplication, and isolates translator from results`() = runTest {
        val translatorInputs = mutableListOf<String>()
        val spyingTranslator = object : CommandTranslator {
            override fun translate(commandText: String): TranslatedCommand {
                translatorInputs += commandText
                return translator.translate(commandText)
            }
        }
        var executedCount = 0
        val fakeExecutor = object : AndroidActionExecutor {
            override suspend fun execute(action: CommandAction): ExecutionOutcome {
                executedCount++
                return ExecutionOutcome(
                    status = CommandStatus.SUCCESS,
                    message = "Battery: 87% PRIVATE_RESULT_MARKER",
                )
            }
        }
        val sentReplies = mutableListOf<Pair<String, String>>()
        val pipeline = CommandPipeline(
            translator = spyingTranslator,
            validator = validator,
            executor = fakeExecutor,
            securityValidator = securityValidator,
            timeProvider = fakeClock,
        )

        val cmd = IncomingTelegramCommand(
            commandId = "tg-100-1",
            telegramUpdateId = 100L,
            senderChatId = "987654321",
            text = "Battery status",
            receivedAtEpochMs = fakeClock.now,
        )

        val first = pipeline.process(cmd, "987654321", isTelegramConnected = true) { chat, reply ->
            sentReplies += chat to reply
        }
        assertEquals(CommandStatus.SUCCESS, first.status)
        assertEquals(
            listOf(
                CommandStatus.RECEIVED,
                CommandStatus.TRANSLATING,
                CommandStatus.VALIDATING,
                CommandStatus.EXECUTING,
                CommandStatus.SUCCESS,
            ),
            first.statusHistory,
        )
        assertEquals(1, executedCount)
        assertEquals(1, sentReplies.size)
        assertTrue(sentReplies.single().second.contains("PRIVATE_RESULT_MARKER"))
        // Translator ONLY received raw Telegram command text — NEVER executor output!
        assertEquals(listOf("Battery status"), translatorInputs)
        assertFalse(translatorInputs.any { it.contains("PRIVATE_RESULT_MARKER") })

        // Duplicate by commandId is CANCELLED without re-executing or replying.
        val dupId = pipeline.process(cmd.copy(telegramUpdateId = 101L), "987654321", true) { chat, reply ->
            sentReplies += chat to reply
        }
        assertEquals(CommandStatus.CANCELLED, dupId.status)
        assertEquals(1, executedCount)
        assertEquals(1, sentReplies.size)

        // Duplicate by telegramUpdateId is CANCELLED without re-executing or replying.
        val dupUpdate = pipeline.process(cmd.copy(commandId = "tg-100-2"), "987654321", true) { chat, reply ->
            sentReplies += chat to reply
        }
        assertEquals(CommandStatus.CANCELLED, dupUpdate.status)
        assertEquals(1, executedCount)
        assertEquals(1, sentReplies.size)
    }

    @Test
    fun `pipeline blocks unauthorized sender and redacts bot token patterns`() = runTest {
        var executed = false
        val fakeExecutor = object : AndroidActionExecutor {
            override suspend fun execute(action: CommandAction): ExecutionOutcome {
                executed = true
                return ExecutionOutcome(CommandStatus.SUCCESS, "ok")
            }
        }
        val replies = mutableListOf<String>()
        val pipeline = CommandPipeline(
            translator = translator,
            validator = validator,
            executor = fakeExecutor,
            securityValidator = securityValidator,
            timeProvider = fakeClock,
        )

        val unauth = pipeline.process(
            command = IncomingTelegramCommand("c-unauth", 50L, "111222", "Volume 50%", fakeClock.now),
            authorizedChatId = "999888",
            isTelegramConnected = true,
            responseSender = { _, msg -> replies += msg },
        )
        assertEquals(CommandStatus.CANCELLED, unauth.status)
        assertFalse(executed)
        assertTrue(replies.isEmpty())

        val fakeToken = "123456789:ABCDEFGHIJKLMNOPQRSTUVWXYZabcdef12"
        val secretRecord = pipeline.process(
            command = IncomingTelegramCommand("c-secret", 51L, "999888", "Volume 50% $fakeToken", fakeClock.now),
            authorizedChatId = "999888",
            isTelegramConnected = true,
            responseSender = { _, msg -> replies += msg },
        )
        assertEquals(CommandStatus.UNSUPPORTED, secretRecord.status)
        assertFalse(executed)
        assertFalse(secretRecord.sanitizedCommandText.contains(fakeToken))
        assertTrue(replies.none { it.contains(fakeToken) })
    }
}
