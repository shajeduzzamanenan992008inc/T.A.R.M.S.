package com.tarms.app.command

import com.tarms.app.core.common.TimeProvider
import com.tarms.app.security.validation.SecurityValidator
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MasterCommandEngineTest {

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
    fun `translates all master prompt Bangla, Banglish, typo, and abbreviation examples`() {
        assertEquals(CommandAction.SetBluetooth(true), translator.translate("blutooth on koro").action)
        assertEquals(CommandAction.SetBluetooth(true), translator.translate("blututh on").action)
        assertEquals(CommandAction.SetBluetooth(true), translator.translate("blututh on kro").action)
        assertEquals(CommandAction.SetBluetooth(true), translator.translate("bluuutooth ooon").action)
        assertEquals(CommandAction.SetWifi(false), translator.translate("wifi ta bondho koro").action)
        assertEquals(CommandAction.SetWifi(true), translator.translate("wifiii on kro").action)
        assertEquals(CommandAction.SetVolume(50), translator.translate("volum 50 parsant").action)
        assertEquals(CommandAction.SetVolume(100), translator.translate("volume full").action)
        assertEquals(CommandAction.SetVolume(50), translator.translate("volume half").action)
        assertEquals(CommandAction.OpenApp("youtube"), translator.translate("yt open koro").action)
        assertEquals(CommandAction.OpenApp("facebook"), translator.translate("fb open koro").action)
        assertEquals(CommandAction.OpenApp("whatsapp"), translator.translate("wa open koro").action)
        assertEquals(CommandAction.StartScreenShare, translator.translate("screen shere koro").action)
        assertEquals(CommandAction.AdjustBrightness(VolumeDirection.DOWN), translator.translate("foner brightnes komao").action)
        assertEquals(CommandAction.AdjustBrightness(VolumeDirection.UP), translator.translate("brightnes barao").action)
        assertEquals(CommandAction.SetBrightness(100), translator.translate("brightness max").action)
        assertEquals(CommandAction.SetBrightness(80), translator.translate("আলো ৮০%").action)
        assertEquals(CommandAction.SetFlashlight(true), translator.translate("torch jalao").action)
        assertEquals(CommandAction.SetFlashlight(true), translator.translate("flashlight on").action)
        assertEquals(CommandAction.SetFlashlight(false), translator.translate("alo bondho koro").action)
        assertEquals(CommandAction.SetFlashlight(false), translator.translate("টর্চ বন্ধ করো").action)
        assertEquals(CommandAction.CheckDiagnostics, translator.translate("phone er obostha bolo").action)
        assertEquals(CommandAction.SearchApps("youtube"), translator.translate("youtube khuje dao").action)
        assertTrue(translator.translate("app ta khuje dao").action is CommandAction.Ambiguous)
        assertEquals(CommandAction.OpenPlayStore("whatsapp"), translator.translate("play store e whatsapp install korte chai").action)
        val uninstall = translator.translate("facebook uninstall korte chai")
        assertEquals(CommandAction.RequestUninstallApp("facebook"), uninstall.action)
        assertTrue(uninstall.requiresConfirmation)
        assertEquals(CommandAction.RepeatLastCommand, translator.translate("ager command abar koro").action)
        assertEquals(CommandAction.SetAutoRotation(true), translator.translate("auto rotate on").action)
        assertEquals(CommandAction.SetAutoRotation(false), translator.translate("rotation off").action)
        assertEquals(CommandAction.OpenSettings(SettingsSection.HOTSPOT), translator.translate("hotspot settings").action)
        assertEquals(CommandAction.OpenSettings(SettingsSection.MOBILE_DATA), translator.translate("mobile data").action)
        assertEquals(CommandAction.OpenSettings(SettingsSection.DND), translator.translate("do not disturb").action)
        assertEquals(CommandAction.OpenSettings(SettingsSection.DARK_MODE), translator.translate("dark mode").action)
        assertEquals(CommandAction.CheckPermissions, translator.translate("permission status").action)
        assertEquals(CommandAction.CheckConnectionStatus, translator.translate("connection status").action)
        assertEquals(CommandAction.ShowCommandHistory, translator.translate("command history").action)
        assertEquals(CommandAction.EmergencyStop, translator.translate("emergency stop").action)
    }

    @Test
    fun `structured json matches strict command schema`() {
        val bt = translator.translate("blututh on kro")
        val btJson = Json.parseToJsonElement(bt.toStructuredJson()).jsonObject
        assertEquals("BLUETOOTH_ON", btJson["intent"]!!.jsonPrimitive.content)
        assertEquals(0, btJson["parameters"]!!.jsonObject.size)
        assertTrue(btJson["confidence"]!!.jsonPrimitive.double >= 0.9)
        assertFalse(btJson["requires_confirmation"]!!.jsonPrimitive.boolean)

        val uninst = translator.translate("facebook uninstall korte chai")
        val uninstJson = Json.parseToJsonElement(uninst.toStructuredJson()).jsonObject
        assertEquals("REQUEST_UNINSTALL_APP", uninstJson["intent"]!!.jsonPrimitive.content)
        assertEquals("facebook", uninstJson["parameters"]!!.jsonObject["app"]!!.jsonPrimitive.content)
        assertTrue(uninstJson["requires_confirmation"]!!.jsonPrimitive.boolean)
    }

    @Test
    fun `validator checks new app management actions`() {
        assertTrue(validator.validateAction(TranslatedCommand(CommandAction.SearchApps("youtube"), 0.9f)) is CommandValidationResult.Valid)
        assertTrue(validator.validateAction(TranslatedCommand(CommandAction.OpenPlayStore(""), 0.9f)) is CommandValidationResult.Valid)
        assertTrue(validator.validateAction(TranslatedCommand(CommandAction.OpenPlayStore("whatsapp"), 0.9f)) is CommandValidationResult.Valid)
        assertTrue(validator.validateAction(TranslatedCommand(CommandAction.RequestUninstallApp("facebook"), 0.9f, requiresConfirmation = true)) is CommandValidationResult.Valid)
        assertTrue(validator.validateAction(TranslatedCommand(CommandAction.SearchApps("bad;rm -rf /"), 0.9f)) is CommandValidationResult.Invalid)
        assertTrue(validator.validateAction(TranslatedCommand(CommandAction.RequestUninstallApp("bad|cmd"), 0.9f)) is CommandValidationResult.Invalid)
    }

    @Test
    fun `pipeline resolves RepeatLastCommand, ShowCommandHistory, and clears repeat context on EmergencyStop`() = runTest {
        val executedActions = mutableListOf<CommandAction>()
        val fakeExecutor = object : AndroidActionExecutor {
            override suspend fun execute(action: CommandAction): ExecutionOutcome {
                executedActions += action
                return ExecutionOutcome(CommandStatus.SUCCESS, "ok: ${action.actionName}")
            }
        }
        val pipeline = CommandPipeline(
            translator = translator,
            validator = validator,
            executor = fakeExecutor,
            securityValidator = securityValidator,
            timeProvider = fakeClock,
        )

        // Repeat with no previous command returns UNSUPPORTED cleanly.
        val emptyRepeat = pipeline.process(
            command = IncomingTelegramCommand("c-rep-0", 1L, "999", "ager command abar koro", fakeClock.now),
            authorizedChatId = "999",
            isTelegramConnected = true,
        )
        assertEquals(CommandStatus.UNSUPPORTED, emptyRepeat.status)

        // Execute an eligible command.
        val battery = pipeline.process(
            command = IncomingTelegramCommand("c-bat", 2L, "999", "battery status", fakeClock.now),
            authorizedChatId = "999",
            isTelegramConnected = true,
        )
        assertEquals(CommandStatus.SUCCESS, battery.status)

        // Repeat executes CheckBattery again.
        val repeated = pipeline.process(
            command = IncomingTelegramCommand("c-rep-1", 3L, "999", "ager command abar koro", fakeClock.now),
            authorizedChatId = "999",
            isTelegramConnected = true,
        )
        assertEquals(CommandStatus.SUCCESS, repeated.status)
        assertEquals(2, executedActions.count { it == CommandAction.CheckBattery })

        // Destructive uninstall request MUST NOT overwrite repeat context.
        pipeline.process(
            command = IncomingTelegramCommand("c-uninst", 4L, "999", "facebook uninstall korte chai", fakeClock.now),
            authorizedChatId = "999",
            isTelegramConnected = true,
        )
        pipeline.process(
            command = IncomingTelegramCommand("c-rep-2", 5L, "999", "ager command abar koro", fakeClock.now),
            authorizedChatId = "999",
            isTelegramConnected = true,
        )
        assertEquals(1, executedActions.count { it is CommandAction.RequestUninstallApp })
        assertEquals(3, executedActions.count { it == CommandAction.CheckBattery })

        // ShowCommandHistory reports recent records.
        val history = pipeline.process(
            command = IncomingTelegramCommand("c-hist", 6L, "999", "command history", fakeClock.now),
            authorizedChatId = "999",
            isTelegramConnected = true,
        )
        assertEquals(CommandStatus.SUCCESS, history.status)
        assertTrue(history.resultMessage.contains("CHECK_BATTERY"))

        // EmergencyStop clears repeat context.
        val stop = pipeline.process(
            command = IncomingTelegramCommand("c-stop", 7L, "999", "emergency stop", fakeClock.now),
            authorizedChatId = "999",
            isTelegramConnected = true,
        )
        assertEquals(CommandStatus.SUCCESS, stop.status)
        val afterStopRepeat = pipeline.process(
            command = IncomingTelegramCommand("c-rep-3", 8L, "999", "ager command abar koro", fakeClock.now),
            authorizedChatId = "999",
            isTelegramConnected = true,
        )
        assertEquals(CommandStatus.UNSUPPORTED, afterStopRepeat.status)
    }
}
