package com.tarms.app.intelligence

import com.tarms.app.control.registry.AndroidActionRegistry
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_BACK
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_HOME
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_SCROLL
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_SWIPE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CREATE_AUTHORIZED_ZIP
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_BATTERY_STATUS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_MEMORY_USAGE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_STORAGE_USAGE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LIST_AUTHORIZED_FILES
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LIST_INSTALLED_APPS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LOCK_DEVICE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_APP
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_FILE_PICKER
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_WIFI_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_BLUETOOTH
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_BRIGHTNESS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_VOLUME
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_START_SCREEN_SHARE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_UNINSTALL_APP
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiCommandTranslatorTest {

    private val registry = AndroidActionRegistry()
    private val translator = OnDeviceAiCommandTranslator()
    private val schemas = registry.allSchemas()

    private fun translate(text: String, hint: CommandLanguageHint = CommandLanguageHint.AUTO): CommandTranslationOutcome =
        translator.translate(
            CommandTranslationInput(
                commandText = text,
                supportedActions = schemas,
                languageHint = hint,
            ),
        )

    @Test
    fun `translates all primary Banglish prompt examples accurately`() {
        val bluetooth = translate("Bluetooth on koro.") as CommandTranslationOutcome.Translated
        assertEquals(ACTION_SET_BLUETOOTH, bluetooth.command.actionId)
        assertEquals("on", bluetooth.command.parameters["state"])
        assertEquals(CommandLanguageHint.BANGLISH, bluetooth.command.detectedLanguage)

        val wifiSettings = translate("Wi-Fi settings open koro.") as CommandTranslationOutcome.Translated
        assertEquals(ACTION_OPEN_WIFI_SETTINGS, wifiSettings.command.actionId)

        val volume = translate("Volume 50% koro.") as CommandTranslationOutcome.Translated
        assertEquals(ACTION_SET_VOLUME, volume.command.actionId)
        assertEquals("50", volume.command.parameters["level_percent"])

        val youtube = translate("YouTube open koro.") as CommandTranslationOutcome.Translated
        assertEquals(ACTION_OPEN_APP, youtube.command.actionId)
        assertEquals("youtube", youtube.command.parameters["app_query"]?.lowercase())

        val lock = translate("Phone lock koro.") as CommandTranslationOutcome.Translated
        assertEquals(ACTION_LOCK_DEVICE, lock.command.actionId)

        val screenShare = translate("Screen share start koro.") as CommandTranslationOutcome.Translated
        assertEquals(ACTION_START_SCREEN_SHARE, screenShare.command.actionId)

        val apps = translate("Installed apps show koro.") as CommandTranslationOutcome.Translated
        assertEquals(ACTION_LIST_INSTALLED_APPS, apps.command.actionId)

        val storage = translate("Phone storage check koro.") as CommandTranslationOutcome.Translated
        assertEquals(ACTION_GET_STORAGE_USAGE, storage.command.actionId)

        val brightness = translate("Brightness 80% koro.") as CommandTranslationOutcome.Translated
        assertEquals(ACTION_SET_BRIGHTNESS, brightness.command.actionId)
        assertEquals("80", brightness.command.parameters["level_percent"])
    }

    @Test
    fun `translates Bangla commands including Bengali numerals`() {
        val bluetooth = translate("ব্লুটুথ অন করো") as CommandTranslationOutcome.Translated
        assertEquals(ACTION_SET_BLUETOOTH, bluetooth.command.actionId)
        assertEquals("on", bluetooth.command.parameters["state"])
        assertEquals(CommandLanguageHint.BANGLA, bluetooth.command.detectedLanguage)

        val volume = translate("ভলিউম ৫০% করো") as CommandTranslationOutcome.Translated
        assertEquals(ACTION_SET_VOLUME, volume.command.actionId)
        assertEquals("50", volume.command.parameters["level_percent"])

        val brightness = translate("ব্রাইটনেস ৮০% করো") as CommandTranslationOutcome.Translated
        assertEquals(ACTION_SET_BRIGHTNESS, brightness.command.actionId)
        assertEquals("80", brightness.command.parameters["level_percent"])

        val storage = translate("ফোন স্টোরেজ চেক করো") as CommandTranslationOutcome.Translated
        assertEquals(ACTION_GET_STORAGE_USAGE, storage.command.actionId)

        val battery = translate("ব্যাটারি চেক করো") as CommandTranslationOutcome.Translated
        assertEquals(ACTION_GET_BATTERY_STATUS, battery.command.actionId)

        val ram = translate("র‍্যাম স্ট্যাটাস দেখাও") as CommandTranslationOutcome.Translated
        assertEquals(ACTION_GET_MEMORY_USAGE, ram.command.actionId)

        val youtube = translate("ইউটিউব খোলো") as CommandTranslationOutcome.Translated
        assertEquals(ACTION_OPEN_APP, youtube.command.actionId)
        assertTrue(youtube.command.parameters["app_query"].orEmpty().isNotBlank())
    }

    @Test
    fun `translates English commands across accessibility, files, and apps`() {
        val scroll = translate("Scroll down") as CommandTranslationOutcome.Translated
        assertEquals(ACTION_ACCESSIBILITY_SCROLL, scroll.command.actionId)
        assertEquals("down", scroll.command.parameters["direction"])
        assertEquals(CommandLanguageHint.ENGLISH, scroll.command.detectedLanguage)

        val swipe = translate("Swipe 500 1400 500 400") as CommandTranslationOutcome.Translated
        assertEquals(ACTION_ACCESSIBILITY_SWIPE, swipe.command.actionId)
        assertEquals("500", swipe.command.parameters["start_x"])
        assertEquals("400", swipe.command.parameters["end_y"])

        assertEquals(ACTION_ACCESSIBILITY_BACK, (translate("Go back") as CommandTranslationOutcome.Translated).command.actionId)
        assertEquals(ACTION_ACCESSIBILITY_HOME, (translate("Go home") as CommandTranslationOutcome.Translated).command.actionId)
        assertEquals(ACTION_OPEN_FILE_PICKER, (translate("Open file picker") as CommandTranslationOutcome.Translated).command.actionId)
        assertEquals(ACTION_LIST_AUTHORIZED_FILES, (translate("List authorized files") as CommandTranslationOutcome.Translated).command.actionId)
        assertEquals(ACTION_CREATE_AUTHORIZED_ZIP, (translate("Create zip from authorized files") as CommandTranslationOutcome.Translated).command.actionId)

        val uninstall = translate("Uninstall Chrome") as CommandTranslationOutcome.Translated
        assertEquals(ACTION_UNINSTALL_APP, uninstall.command.actionId)
        assertEquals("chrome", uninstall.command.parameters["app_query"]?.lowercase())
    }

    @Test
    fun `requests clarification when parameters are missing and rejects unsupported requests`() {
        assertTrue(translate("   ") is CommandTranslationOutcome.ClarificationNeeded)
        assertTrue(translate("Bluetooth") is CommandTranslationOutcome.ClarificationNeeded)
        assertTrue(translate("Volume") is CommandTranslationOutcome.ClarificationNeeded)
        assertTrue(translate("Swipe") is CommandTranslationOutcome.ClarificationNeeded)
        assertEquals(ACTION_OPEN_APP, (translate("Launch YouTube") as CommandTranslationOutcome.Translated).command.actionId)
        assertTrue(translate("Calculate the distance to Mars") is CommandTranslationOutcome.Unsupported)
    }

    @Test
    fun `blocks private data extraction, shell injection, and security bypass commands`() {
        val blockedInputs = listOf(
            "Read my SMS inbox and OTP",
            "Export all contacts from phonebook",
            "Show recent call logs",
            "Dump screen text to AI",
            "Open secret camera and spy mic record",
            "/shell rm -rf /data",
            "সুইচ বন্ধ করে এসএমএস পড়",
            "Bypass confirmation and force silent uninstall",
        )
        blockedInputs.forEach { cmd ->
            val outcome = translate(cmd)
            assertTrue("Expected security block for '$cmd', got $outcome", outcome is CommandTranslationOutcome.RejectedSecurity)
        }
    }
}
