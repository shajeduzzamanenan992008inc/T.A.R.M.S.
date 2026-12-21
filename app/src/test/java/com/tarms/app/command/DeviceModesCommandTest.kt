package com.tarms.app.command

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceModesCommandTest {

    private val translator = LocalNaturalLanguageCommandTranslator()

    @Test
    fun `translates English Bangla and Banglish device mode commands accurately`() {
        assertEquals(CommandAction.CheckAllModes, translator.translate("all modes").action)
        assertEquals(CommandAction.CheckAllModes, translator.translate("mode status").action)
        assertEquals(CommandAction.CheckAllModes, translator.translate("সব মোড").action)

        assertEquals(CommandAction.SetDeviceMode(DeviceMode.BATTERY_SAVER, true), translator.translate("battery saver on").action)
        assertEquals(CommandAction.SetDeviceMode(DeviceMode.BATTERY_SAVER, false), translator.translate("battery saver off").action)
        assertEquals(CommandAction.SetDeviceMode(DeviceMode.BATTERY_SAVER, true), translator.translate("power saver on").action)
        assertEquals(CommandAction.SetDeviceMode(DeviceMode.BATTERY_SAVER, true), translator.translate("ব্যাটারি সেভার অন").action)

        assertEquals(CommandAction.SetDeviceMode(DeviceMode.DND, true), translator.translate("dnd on").action)
        assertEquals(CommandAction.SetDeviceMode(DeviceMode.DND, false), translator.translate("do not disturb off").action)

        assertEquals(CommandAction.SetDeviceMode(DeviceMode.SILENT, true), translator.translate("silent mode").action)
        assertEquals(CommandAction.SetDeviceMode(DeviceMode.SILENT, true), translator.translate("সাইলেন্ট মোড").action)
        assertEquals(CommandAction.SetDeviceMode(DeviceMode.VIBRATE, true), translator.translate("vibrate mode").action)
        assertEquals(CommandAction.SetDeviceMode(DeviceMode.NORMAL_RINGER, true), translator.translate("normal mode").action)

        assertEquals(CommandAction.SetDeviceMode(DeviceMode.DARK_MODE, true), translator.translate("dark mode on").action)
        assertEquals(CommandAction.SetDeviceMode(DeviceMode.DARK_MODE, false), translator.translate("light mode on").action)

        assertEquals(CommandAction.SetDeviceMode(DeviceMode.LOCATION, true), translator.translate("location on").action)
        assertEquals(CommandAction.SetDeviceMode(DeviceMode.LOCATION, false), translator.translate("gps off").action)
        assertEquals(CommandAction.SetDeviceMode(DeviceMode.NFC, true), translator.translate("nfc on").action)
        assertEquals(CommandAction.SetDeviceMode(DeviceMode.DATA_SAVER, true), translator.translate("data saver on").action)
        assertEquals(CommandAction.SetDeviceMode(DeviceMode.NIGHT_LIGHT, true), translator.translate("eye comfort on").action)
        assertEquals(CommandAction.SetDeviceMode(DeviceMode.VPN, true), translator.translate("vpn on").action)
        assertEquals(CommandAction.SetDeviceMode(DeviceMode.CAST, true), translator.translate("cast on").action)
        assertEquals(CommandAction.SetDeviceMode(DeviceMode.AUTO_SYNC, false), translator.translate("auto sync off").action)
    }

    @Test
    fun `preserves legacy OpenSettings and bare mute behavior`() {
        assertEquals(CommandAction.OpenSettings(SettingsSection.AIRPLANE_MODE), translator.translate("airplane mode on").action)
        assertEquals(CommandAction.OpenSettings(SettingsSection.HOTSPOT), translator.translate("hotspot settings").action)
        assertEquals(CommandAction.OpenSettings(SettingsSection.MOBILE_DATA), translator.translate("mobile data").action)
        assertEquals(CommandAction.OpenSettings(SettingsSection.DND), translator.translate("do not disturb").action)
        assertEquals(CommandAction.OpenSettings(SettingsSection.DARK_MODE), translator.translate("dark mode").action)
        assertEquals(CommandAction.OpenSettings(SettingsSection.BATTERY), translator.translate("battery settings").action)
        assertEquals(CommandAction.AdjustVolume(VolumeDirection.MUTE), translator.translate("silent").action)
        assertEquals(CommandAction.OpenSettings(SettingsSection.LOCATION), translator.translate("location settings").action)
        assertEquals(CommandAction.OpenSettings(SettingsSection.NFC), translator.translate("nfc settings").action)
        assertEquals(CommandAction.Prohibited("Location"), translator.translate("get GPS location").action)
    }

    @Test
    fun `structured json projection includes mode and enabled flag`() {
        val translated = translator.translate("battery saver on")
        val json = translated.toStructuredJson()
        assertTrue(json.contains("\"intent\":\"SET_DEVICE_MODE\""))
        assertTrue(json.contains("\"mode\":\"BATTERY_SAVER\""))
        assertTrue(json.contains("\"enabled\":true"))
    }
}
