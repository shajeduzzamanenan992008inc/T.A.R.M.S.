package com.tarms.app.command

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class Phase2CommandRepairTest {

    private lateinit var translator: LocalNaturalLanguageCommandTranslator

    @Before
    fun setUp() {
        translator = LocalNaturalLanguageCommandTranslator()
    }

    @Test
    fun `translates all exact Phase 2 spelling-mistake and Banglish examples`() {
        // System toggles with spelling mistakes
        assertEquals(CommandAction.SetBluetooth(true), translator.translate("blutooth on koro").action)
        assertEquals(CommandAction.SetBluetooth(true), translator.translate("blututh on").action)
        assertEquals(CommandAction.SetBluetooth(true), translator.translate("blu tut on kore dao").action)
        assertEquals(CommandAction.SetWifi(false), translator.translate("wifi bondo koro").action)
        assertEquals(CommandAction.SetWifi(true), translator.translate("wifai on kro").action)

        // Volume, brightness, torch
        assertEquals(CommandAction.SetVolume(50), translator.translate("volum 50 parsant").action)
        assertEquals(CommandAction.AdjustBrightness(VolumeDirection.DOWN), translator.translate("brightnes komao").action)
        assertEquals(CommandAction.SetFlashlight(true), translator.translate("torch jalau").action)
        assertEquals(CommandAction.SetFlashlight(false), translator.translate("torch off kro").action)

        // Screen share & diagnostics
        assertEquals(CommandAction.StartScreenShare, translator.translate("screen shere koro").action)
        assertEquals(CommandAction.CheckDiagnostics, translator.translate("foner status bolo").action)

        // App search & launch
        assertEquals(CommandAction.OpenApp("youtube"), translator.translate("yt kholo").action)
        assertEquals(CommandAction.OpenApp("youtube"), translator.translate("youtub open kro").action)
        assertTrue(translator.translate("app khuje dao").action is CommandAction.Ambiguous)
        assertEquals(CommandAction.SearchApps("youtube"), translator.translate("yt search koro").action)
        assertEquals(CommandAction.SearchApps("chrome"), translator.translate("chrome ta ber koro").action)
        assertEquals(CommandAction.OpenApp("whatsapp"), translator.translate("whatsapp open").action)
        assertEquals(CommandAction.OpenApp("calculator"), translator.translate("calculator kholo").action)
        assertEquals(CommandAction.ListInstalledApps, translator.translate("installed app gula dekhao").action)

        // Play Store install & uninstall
        assertEquals(CommandAction.OpenPlayStore("whatsapp"), translator.translate("whatsapp install koro").action)
        val uninstall = translator.translate("facebook uninstall koro")
        assertEquals(CommandAction.RequestUninstallApp("facebook"), uninstall.action)
        assertTrue(uninstall.requiresConfirmation)
    }

    @Test
    fun `handles additional typo aliases and prevents fuzzy collisions`() {
        assertEquals(CommandAction.OpenApp("whatsapp"), translator.translate("whatsap open kro").action)
        assertEquals(CommandAction.OpenApp("instagram"), translator.translate("instgram kholo").action)
        assertEquals(CommandAction.OpenApp("calculator"), translator.translate("calcultor open").action)
        assertEquals(CommandAction.OpenSettings(SettingsSection.AIRPLANE_MODE), translator.translate("airplane mode on").action)
        assertEquals(CommandAction.OpenSettings(SettingsSection.AIRPLANE_MODE), translator.translate("aeroplane mode off").action)
        assertEquals(CommandAction.OpenPlayStore("telegram"), translator.translate("telegram install korte chai").action)
        assertEquals(CommandAction.SetAutoRotation(false), translator.translate("rotation off").action)
        assertEquals(CommandAction.SetAutoRotation(true), translator.translate("auto rotate on").action)
        assertEquals(CommandAction.StopScreenShare, translator.translate("screen shere bondho koro").action)
    }
}
