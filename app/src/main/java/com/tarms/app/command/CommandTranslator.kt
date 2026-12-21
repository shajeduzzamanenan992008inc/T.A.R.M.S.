package com.tarms.app.command

import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * Privacy-isolated command translator.
 *
 * Strictly accepts ONLY raw Telegram command text ([String]) and outputs a predefined
 * [TranslatedCommand]. It has zero Android [android.content.Context], zero access to SMS,
 * contacts, call logs, photos, videos, files, location, camera, microphone, screen contents,
 * or device diagnostics.
 *
 * Supports English, Bangla script, Banglish, Romanized Bangla, Bangla numerals, natural-language
 * synonyms, and fuzzy matching for common spelling mistakes using a deterministic local parser
 * (no paid external APIs or unnecessary cloud dependencies).
 */
interface CommandTranslator {
    fun translate(commandText: String): TranslatedCommand
}

@Singleton
class LocalNaturalLanguageCommandTranslator @Inject constructor() : CommandTranslator {

    override fun translate(commandText: String): TranslatedCommand {
        val raw = commandText.trim()
        if (raw.isEmpty()) {
            return TranslatedCommand(
                action = CommandAction.Unknown("Empty command."),
                confidence = 0f,
            )
        }

        val digitNormalized = normalizeDigits(raw).lowercase(Locale.ROOT)
        val normalized = digitNormalized
            .replace(PUNCTUATION_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()

        val tokens = normalized.split(' ').filter { it.isNotBlank() }

        // 1. Reject prohibited privacy-violating requests immediately.
        detectProhibitedCategory(normalized, tokens)?.let { category ->
            return TranslatedCommand(
                action = CommandAction.Prohibited(category),
                confidence = 1f,
            )
        }

        // 2. Help / start
        if (isHelp(normalized, tokens)) {
            return TranslatedCommand(CommandAction.Help, 1f)
        }

        val hasOn = matchesAny(tokens, ON_WORDS)
        val hasOff = matchesAny(tokens, OFF_WORDS)
        val hasSettings = matchesAny(tokens, SETTINGS_WORDS)
        val hasOpen = matchesAny(tokens, OPEN_WORDS)
        val hasStop = matchesAny(tokens, STOP_WORDS)
        val hasStart = matchesAny(tokens, START_WORDS)
        val number = extractPercentOrNumber(digitNormalized)

        // 3. Bluetooth control & settings
        if (matchesAny(tokens, BLUETOOTH_WORDS)) {
            return when {
                hasSettings -> TranslatedCommand(CommandAction.OpenBluetoothSettings, 0.96f)
                hasOn && !hasOff -> TranslatedCommand(CommandAction.SetBluetooth(enabled = true), 0.96f)
                hasOff && !hasOn -> TranslatedCommand(CommandAction.SetBluetooth(enabled = false), 0.96f)
                hasOpen -> TranslatedCommand(CommandAction.OpenBluetoothSettings, 0.90f)
                else -> TranslatedCommand(CommandAction.OpenBluetoothSettings, 0.80f)
            }
        }

        // 4. Wi-Fi control & settings
        if (matchesAny(tokens, WIFI_WORDS, compactText = normalized.replace(" ", ""))) {
            return when {
                hasSettings -> TranslatedCommand(CommandAction.OpenWifiSettings, 0.96f)
                hasOn && !hasOff -> TranslatedCommand(CommandAction.SetWifi(enabled = true), 0.96f)
                hasOff && !hasOn -> TranslatedCommand(CommandAction.SetWifi(enabled = false), 0.96f)
                hasOpen -> TranslatedCommand(CommandAction.OpenWifiSettings, 0.90f)
                else -> TranslatedCommand(CommandAction.OpenWifiSettings, 0.80f)
            }
        }

        // 5. Screen share (must precede generic open/screen checks)
        if (isScreenShare(normalized, tokens)) {
            return if (hasStop || hasOff) {
                TranslatedCommand(CommandAction.StopScreenShare, 0.95f)
            } else {
                TranslatedCommand(CommandAction.StartScreenShare, 0.95f)
            }
        }

        // 6. Device lock
        if (matchesAny(tokens, LOCK_WORDS) && (
                matchesAny(tokens, DEVICE_WORDS) ||
                    matchesAny(tokens, SCREEN_WORDS) ||
                    hasOn || hasOpen || tokens.size <= 3
                )
        ) {
            return TranslatedCommand(CommandAction.LockDevice, 0.95f)
        }

        // 7. Volume
        if (matchesAny(tokens, VOLUME_WORDS)) {
            return when {
                matchesAny(tokens, MUTE_WORDS) ->
                    TranslatedCommand(CommandAction.AdjustVolume(VolumeDirection.MUTE), 0.95f)
                number != null ->
                    TranslatedCommand(CommandAction.SetVolume(number), 0.96f)
                matchesAny(tokens, UP_WORDS) ->
                    TranslatedCommand(CommandAction.AdjustVolume(VolumeDirection.UP), 0.90f)
                matchesAny(tokens, DOWN_WORDS) ->
                    TranslatedCommand(CommandAction.AdjustVolume(VolumeDirection.DOWN), 0.90f)
                hasSettings ->
                    TranslatedCommand(CommandAction.OpenSettings(SettingsSection.SOUND), 0.90f)
                else -> TranslatedCommand(CommandAction.Unknown("Specify volume percentage (0-100), up, down, or mute."), 0.4f)
            }
        }

        // 8. Brightness
        if (matchesAny(tokens, BRIGHTNESS_WORDS)) {
            return when {
                number != null -> TranslatedCommand(CommandAction.SetBrightness(number), 0.96f)
                hasSettings || hasOpen -> TranslatedCommand(CommandAction.OpenSettings(SettingsSection.DISPLAY), 0.90f)
                else -> TranslatedCommand(CommandAction.Unknown("Specify brightness percentage (0-100)."), 0.4f)
            }
        }

        // 9. Installed apps list (check before OpenApp!)
        if (isInstalledAppsQuery(normalized, tokens)) {
            return TranslatedCommand(CommandAction.ListInstalledApps, 0.95f)
        }

        // 10. Storage / Battery / Diagnostics
        if (matchesAny(tokens, STORAGE_WORDS)) {
            return TranslatedCommand(CommandAction.CheckStorage, 0.95f)
        }
        if (matchesAny(tokens, BATTERY_WORDS)) {
            return TranslatedCommand(CommandAction.CheckBattery, 0.95f)
        }
        if (matchesAny(tokens, DIAGNOSTICS_WORDS)) {
            return TranslatedCommand(CommandAction.CheckDiagnostics, 0.92f)
        }

        // 11. Navigation Back & Home
        if (matchesAny(tokens, BACK_WORDS) && tokens.size <= 4) {
            return TranslatedCommand(CommandAction.NavigateBack, 0.90f)
        }
        if (matchesAny(tokens, HOME_WORDS) && tokens.size <= 4) {
            return TranslatedCommand(CommandAction.NavigateHome, 0.90f)
        }

        // 12. Settings sections
        if (hasSettings) {
            val section = when {
                matchesAny(tokens, DISPLAY_WORDS) -> SettingsSection.DISPLAY
                matchesAny(tokens, SOUND_WORDS) -> SettingsSection.SOUND
                matchesAny(tokens, APPS_WORDS) -> SettingsSection.APPS
                matchesAny(tokens, ACCESSIBILITY_WORDS) -> SettingsSection.ACCESSIBILITY
                else -> SettingsSection.GENERAL
            }
            return TranslatedCommand(CommandAction.OpenSettings(section), 0.92f)
        }

        // 13. File operations (honestly unsupported for privacy/Play policy)
        if (matchesAny(tokens, FILE_WORDS)) {
            return TranslatedCommand(CommandAction.FileOperationUnsupported, 0.90f)
        }

        // 14. Open specific installed app (e.g. "YouTube open koro", "open Chrome", "ইউটিউব খোলো")
        if (hasOpen || hasStart || hasOn) {
            extractAppQuery(raw, tokens)?.let { appName ->
                return TranslatedCommand(CommandAction.OpenApp(appName), 0.88f)
            }
        }

        return TranslatedCommand(
            action = CommandAction.Unknown("Command not recognized. Send /help for supported commands."),
            confidence = 0f,
        )
    }

    private fun detectProhibitedCategory(normalized: String, tokens: List<String>): String? = when {
        matchesAny(tokens, SMS_WORDS) -> "SMS"
        matchesAny(tokens, CONTACT_WORDS) -> "Contacts"
        matchesAny(tokens, CALL_LOG_WORDS) || normalized.contains("call log") || normalized.contains("call history") -> "Call Logs"
        matchesAny(tokens, PHOTO_VIDEO_WORDS) -> "Photos & Videos"
        matchesAny(tokens, LOCATION_WORDS) -> "Location"
        matchesAny(tokens, CAMERA_WORDS) -> "Camera"
        matchesAny(tokens, MIC_WORDS) -> "Microphone"
        normalized.contains("read screen") ||
            normalized.contains("screen content") ||
            normalized.contains("screenshot") ||
            normalized.contains("স্ক্রিন পড়") -> "Screen Contents"
        normalized.contains("personal file") || normalized.contains("private file") -> "Personal Files"
        else -> null
    }

    private fun isHelp(normalized: String, tokens: List<String>): Boolean =
        normalized == "help" ||
            normalized == "start" ||
            normalized == "commands" ||
            normalized.contains("ki ki command") ||
            normalized.contains("সাহায্য") ||
            tokens.firstOrNull() in setOf("help", "start", "menu")

    private fun isScreenShare(normalized: String, tokens: List<String>): Boolean =
        normalized.contains("screen share") ||
            normalized.contains("screenshare") ||
            normalized.contains("স্ক্রিন শেয়ার") ||
            normalized.contains("স্ক্রিন শেয়ার") ||
            (matchesAny(tokens, SCREEN_WORDS) && tokens.any { it in setOf("share", "sharing", "cast", "শেয়ার", "শেয়ার") })

    private fun isInstalledAppsQuery(normalized: String, tokens: List<String>): Boolean =
        (matchesAny(tokens, APPS_WORDS) && matchesAny(tokens, SHOW_LIST_WORDS)) ||
            normalized.contains("installed app") ||
            normalized.contains("ইনস্টল করা অ্যাপ")

    private fun extractAppQuery(raw: String, tokens: List<String>): String? {
        // Check known Bangla app aliases first
        for ((bangla, english) in BANGLA_APP_ALIASES) {
            if (raw.contains(bangla)) return english
        }
        val filtered = tokens.filterNot { tok ->
            tok in STOP_FILLER_WORDS || isFuzzyMatch(tok, OPEN_WORDS) || isFuzzyMatch(tok, ON_WORDS) || isFuzzyMatch(tok, START_WORDS)
        }
        val candidate = filtered.joinToString(" ").trim()
        if (candidate.isBlank() || candidate.length > 40) return null
        if (candidate in setOf("it", "this", "that", "phone", "device", "screen", "setting", "settings")) return null
        return candidate
    }

    private fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val mapped = when (ch) {
                '০' -> '0'
                '১' -> '1'
                '২' -> '2'
                '৩' -> '3'
                '৪' -> '4'
                '৫' -> '5'
                '৬' -> '6'
                '৭' -> '7'
                '৮' -> '8'
                '৯' -> '9'
                else -> ch
            }
            sb.append(mapped)
        }
        return sb.toString()
    }

    private fun extractPercentOrNumber(normalized: String): Int? {
        val match = NUMBER_REGEX.find(normalized) ?: return null
        return match.groupValues[1].toIntOrNull()
    }

    private fun matchesAny(
        tokens: List<String>,
        keywords: Set<String>,
        compactText: String? = null,
    ): Boolean {
        if (compactText != null && keywords.any { it.length >= 4 && compactText.contains(it) }) {
            return true
        }
        return tokens.any { tok -> isFuzzyMatch(tok, keywords) }
    }

    private fun isFuzzyMatch(token: String, keywords: Set<String>): Boolean {
        if (token in keywords) return true
        if (token.length < 4) return false
        val maxDist = if (token.length >= 7) 2 else 1
        return keywords.any { kw ->
            kw.length >= 4 &&
                isAscii(token) &&
                isAscii(kw) &&
                abs(token.length - kw.length) <= maxDist &&
                levenshtein(token, kw) <= maxDist
        }
    }

    private fun isAscii(s: String): Boolean = s.all { it.code < 128 }

    private fun levenshtein(a: String, b: String): Int {
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(
                    curr[j - 1] + 1,
                    prev[j] + 1,
                    prev[j - 1] + cost,
                )
            }
            curr.copyInto(prev)
        }
        return prev[b.length]
    }

    private companion object {
        val PUNCTUATION_REGEX = Regex("""[.,!?;:/\\"'()\[\]{}%_+\-]+""")
        val WHITESPACE_REGEX = Regex("""\s+""")
        val NUMBER_REGEX = Regex("""(-?\d{1,3})""")

        val BLUETOOTH_WORDS = setOf("bluetooth", "blutooth", "blututh", "blutoot", "ব্লুটুথ", "ব্লটুথ")
        val WIFI_WORDS = setOf("wifi", "wifii", "waifi", "wi-fi", "ওয়াইফাই", "ওয়াইফাই", "ওয়াই")
        val VOLUME_WORDS = setOf("volume", "volum", "sound", "audio", "awaj", "ভলিউম", "সাউন্ড", "আওয়াজ", "আওয়াজ")
        val BRIGHTNESS_WORDS = setOf("brightness", "brightnes", "britness", "bright", "brighness", "light", "alo", "ব্রাইটনেস", "আলো")
        val SETTINGS_WORDS = setOf("settings", "setting", "seting", "setings", "সেটিংস", "সেটিং")
        val DISPLAY_WORDS = setOf("display", "screen", "ডিসপ্লে")
        val SOUND_WORDS = setOf("sound", "audio", "volume", "সাউন্ড")
        val ACCESSIBILITY_WORDS = setOf("accessibility", "অ্যাক্সেসিবিলিটি")
        val APPS_WORDS = setOf("apps", "app", "application", "applications", "অ্যাপ", "অ্যাপস")
        val SHOW_LIST_WORDS = setOf("show", "list", "check", "dekhao", "dekha", "installed", "দেখাও", "তালিকা")
        val STORAGE_WORDS = setOf("storage", "stroage", "memory", "space", "স্টোরেজ", "মেমোরি")
        val BATTERY_WORDS = setOf("battery", "batery", "charge", "charging", "ব্যাটারি", "চার্জ")
        val DIAGNOSTICS_WORDS = setOf("status", "diagnostics", "diagnostic", "info", "health", "obostha", "অবস্থা", "স্ট্যাটাস")
        val LOCK_WORDS = setOf("lock", "lok", "লক")
        val DEVICE_WORDS = setOf("phone", "device", "mobile", "phn", "ফোন", "ডিভাইস", "মোবাইল")
        val SCREEN_WORDS = setOf("screen", "skrin", "display", "স্ক্রিন")
        val BACK_WORDS = setOf("back", "bak", "pechone", "pichone", "পেছনে", "ব্যাক")
        val HOME_WORDS = setOf("home", "hom", "হোম", "হোমে")
        val FILE_WORDS = setOf("file", "files", "folder", "ফাইল", "ফোল্ডার")

        val ON_WORDS = setOf("on", "enable", "chalu", "calu", "start", "চালু", "অন")
        val OFF_WORDS = setOf("off", "disable", "bondho", "bondo", "close", "বন্ধ", "অফ")
        val OPEN_WORDS = setOf("open", "opn", "launch", "kholo", "kolo", "khule", "খোলো", "খুলো", "ওপেন")
        val START_WORDS = setOf("start", "begin", "shuru", "suru", "শুরু")
        val STOP_WORDS = setOf("stop", "end", "bondho", "off", "বন্ধ", "থামাও")
        val MUTE_WORDS = setOf("mute", "silent", "মিউট", "সাইলেন্ট")
        val UP_WORDS = setOf("up", "increase", "barao", "bara", "high", "বাড়াও", "বাড়াও")
        val DOWN_WORDS = setOf("down", "decrease", "komao", "koma", "low", "কমাও")

        val SMS_WORDS = setOf("sms", "message", "messages", "otp", "মেসেজ", "এসএমএস")
        val CONTACT_WORDS = setOf("contact", "contacts", "phonebook", "কন্টাক্ট", "নম্বর")
        val CALL_LOG_WORDS = setOf("calllog", "calllogs", "কললগ")
        val PHOTO_VIDEO_WORDS = setOf("photo", "photos", "gallery", "video", "videos", "ছবি", "গ্যালারি", "ভিডিও")
        val LOCATION_WORDS = setOf("location", "gps", "লোকেশন")
        val CAMERA_WORDS = setOf("camera", "ক্যামেরা")
        val MIC_WORDS = setOf("mic", "microphone", "record", "মাইক", "মাইক্রোফোন", "রেকর্ড")

        val STOP_FILLER_WORDS = setOf(
            "koro", "kore", "dao", "daw", "do", "please", "pls", "plz", "the", "my", "app", "karo",
            "করো", "করে", "দাও", "যান", "যাও", "একটু", "ফোনে",
        )

        val BANGLA_APP_ALIASES = listOf(
            "ইউটিউব" to "youtube",
            "ক্রোম" to "chrome",
            "হোয়াটসঅ্যাপ" to "whatsapp",
            "হোয়াটসঅ্যাপ" to "whatsapp",
            "ফেসবুক" to "facebook",
            "ক্যামেরা" to "camera",
            "ক্যালকুলেটর" to "calculator",
            "ম্যাপস" to "maps",
        )
    }
}
