package com.tarms.app.command

import com.tarms.app.intelligence.CommandIntentSchema
import com.tarms.app.intelligence.CommandUnderstandingResult
import com.tarms.app.intelligence.HybridSpellingCorrector
import com.tarms.app.intelligence.lid.LanguageIdResult
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * Privacy-isolated command translator.
 *
 * Strictly accepts ONLY raw Telegram command text ([String]) and outputs a predefined
 * [TranslatedCommand] or [CommandUnderstandingResult]. It has zero Android
 * [android.content.Context], zero access to SMS, contacts, call logs, photos, videos, files,
 * location, camera, microphone, screen contents, or device diagnostics.
 *
 * Supports English, Bangla script, Banglish, Romanized Bangla, Bangla numerals, natural-language
 * synonyms, and fuzzy matching for common spelling mistakes using a deterministic local rule +
 * hybrid spelling/phonetic engine (NOT a neural LLM; no paid external APIs required).
 */
interface CommandTranslator {
    fun translate(commandText: String): TranslatedCommand

    fun translateWithLanguage(
        commandText: String,
        languageResult: LanguageIdResult? = null,
    ): CommandUnderstandingResult = CommandUnderstandingResult.fromLanguageAndTranslation(
        rawText = commandText.trim(),
        normalizedText = commandText.trim().lowercase(Locale.ROOT),
        languageResult = languageResult,
        translatedCommand = translate(commandText),
    )
}

@Singleton
class LocalNaturalLanguageCommandTranslator @Inject constructor() : CommandTranslator {

    override fun translateWithLanguage(
        commandText: String,
        languageResult: LanguageIdResult?,
    ): CommandUnderstandingResult {
        val raw = commandText.trim()
        val stripped = LEADING_COMMAND_PREFIX_REGEX.replace(raw, "").trim()
        val normalized = normalizePhrases(
            normalizeDigits(stripped).lowercase(Locale.ROOT)
                .replace(PUNCTUATION_REGEX, " ")
                .replace(WHITESPACE_REGEX, " ")
                .trim(),
        )
        val translated = translate(commandText)
        val needsCloud = translated.action is CommandAction.Unknown ||
            (languageResult?.needsCloudFallback == true && translated.confidence < 0.72f)
        return CommandUnderstandingResult.fromLanguageAndTranslation(
            rawText = raw,
            normalizedText = normalized,
            languageResult = languageResult,
            translatedCommand = translated,
            needsCloudFallback = needsCloud,
        )
    }

    override fun translate(commandText: String): TranslatedCommand {
        val raw = commandText.trim()
        if (raw.isEmpty()) {
            return TranslatedCommand(
                action = CommandAction.Unknown("Empty command."),
                confidence = 0f,
            )
        }

        val stripped = LEADING_COMMAND_PREFIX_REGEX.replace(raw, "").trim()
        if (stripped.isEmpty()) {
            return TranslatedCommand(CommandAction.Help, 1f)
        }

        val digitNormalized = normalizeDigits(stripped).lowercase(Locale.ROOT)
        val cleaned = normalizePhrases(
            digitNormalized
                .replace(PUNCTUATION_REGEX, " ")
                .replace(WHITESPACE_REGEX, " ")
                .trim(),
        )

        val rawTokens = cleaned.split(' ').filter { it.isNotBlank() }
        val banglishNormalizedTokens = rawTokens.map { normalizeBanglishToken(it) }
        val spellingContext = banglishNormalizedTokens.toSet()
        val tokens = banglishNormalizedTokens.map { tok ->
            // Avoid altering tokens that already have an explicit Banglish/alias normalization or exact keyword match.
            if (tok in BANGLISH_NORMALIZATIONS || tok in APP_ALIASES || tok in STOP_FILLER_WORDS || tok.all { it.isDigit() }) {
                tok
            } else {
                HybridSpellingCorrector.Default.correctToken(tok, spellingContext).corrected
            }
        }
        val normalized = tokens.joinToString(" ")

        // 0. Reject explicit prompt-injection / shell-injection payloads before any rule matches.
        if (CommandIntentSchema.containsPromptInjection(stripped)) {
            return TranslatedCommand(
                action = CommandAction.Prohibited("Unsafe Command Payload"),
                confidence = 1f,
                translatorEngine = "hybrid-local-v4",
            )
        }

        // 1. Reject prohibited privacy-violating requests immediately.
        detectProhibitedCategory(normalized, tokens)?.let { category ->
            return TranslatedCommand(
                action = CommandAction.Prohibited(category),
                confidence = 1f,
                translatorEngine = "hybrid-local-v4",
            )
        }

        // 1b. Guard unrelated conversational chat so greetings never trigger app opens/actions.
        if (isConversationalChat(normalized, tokens)) {
            return TranslatedCommand(
                action = CommandAction.Unknown("That looks like casual conversation rather than a device command. Send /help for supported commands."),
                confidence = 0.20f,
                translatorEngine = "hybrid-local-v4",
            )
        }

        // 1c. Reject multi-command or contradictory compound requests cleanly instead of executing half.
        detectCompoundOrContradictoryCommand(normalized, tokens)?.let { prompt ->
            return TranslatedCommand(
                action = CommandAction.Ambiguous(prompt),
                confidence = 0.35f,
                translatorEngine = "hybrid-local-v4",
            )
        }

        // 2. Help / start
        if (isHelp(normalized, tokens)) {
            return TranslatedCommand(CommandAction.Help, 1f, translatorEngine = "hybrid-local-v4")
        }

        // 3. Emergency stop, disconnect (confirmation required), & contextual repeat
        if (isEmergencyStop(normalized, tokens)) {
            return TranslatedCommand(CommandAction.EmergencyStop, 0.98f, translatorEngine = "hybrid-local-v4")
        }
        if (isDisconnectCommand(normalized, tokens)) {
            return TranslatedCommand(
                action = CommandAction.Disconnect,
                confidence = 0.96f,
                translatorEngine = "hybrid-local-v4",
                requiresConfirmation = true,
            )
        }
        if (isRepeatLastCommand(normalized, tokens)) {
            return TranslatedCommand(CommandAction.RepeatLastCommand, 0.95f, translatorEngine = "hybrid-local-v4")
        }

        // 4. Operational owner commands (must precede generic diagnostics / status checks)
        if (isPermissionStatusQuery(normalized, tokens)) {
            return TranslatedCommand(CommandAction.CheckPermissions, 0.95f, translatorEngine = "hybrid-local-v4")
        }
        if (isConnectionStatusQuery(normalized, tokens)) {
            return TranslatedCommand(CommandAction.CheckConnectionStatus, 0.94f, translatorEngine = "hybrid-local-v4")
        }
        if (isCommandHistoryQuery(normalized, tokens)) {
            return TranslatedCommand(CommandAction.ShowCommandHistory, 0.94f, translatorEngine = "hybrid-local-v4")
        }

        val hasOn = matchesAny(tokens, ON_WORDS)
        val hasOff = matchesAny(tokens, OFF_WORDS)
        val hasSettings = matchesAny(tokens, SETTINGS_WORDS)
        val hasOpen = matchesAny(tokens, OPEN_WORDS)
        val hasStop = matchesAny(tokens, STOP_WORDS)
        val hasStart = matchesAny(tokens, START_WORDS)
        val hasUp = matchesAny(tokens, UP_WORDS)
        val hasDown = matchesAny(tokens, DOWN_WORDS)
        val explicitLevel = extractNamedLevel(tokens)
        val number = extractPercentOrNumber(digitNormalized) ?: explicitLevel

        // 5. Bluetooth control & settings
        if (matchesAny(tokens, BLUETOOTH_WORDS)) {
            return when {
                hasSettings -> TranslatedCommand(CommandAction.OpenBluetoothSettings, 0.96f)
                hasOn && hasOff -> TranslatedCommand(
                    CommandAction.Ambiguous("তুমি কি Bluetooth ON নাকি OFF করতে চাচ্ছ? (Say 'Bluetooth on', 'Bluetooth off', or 'Bluetooth settings'.)"),
                    0.45f,
                )
                hasOn -> TranslatedCommand(CommandAction.SetBluetooth(enabled = true), 0.96f)
                hasOff -> TranslatedCommand(CommandAction.SetBluetooth(enabled = false), 0.96f)
                hasOpen -> TranslatedCommand(CommandAction.OpenBluetoothSettings, 0.90f)
                tokens.size == 1 -> TranslatedCommand(
                    CommandAction.Ambiguous("তুমি কি Bluetooth ON করতে চাচ্ছ নাকি OFF? Specify: 'Bluetooth on', 'Bluetooth off', or 'Bluetooth settings'."),
                    0.50f,
                )
                else -> TranslatedCommand(CommandAction.OpenBluetoothSettings, 0.80f)
            }
        }

        // 6. Wi-Fi control & settings
        if (matchesAny(tokens, WIFI_WORDS, compactText = normalized.replace(" ", ""))) {
            return when {
                hasSettings -> TranslatedCommand(CommandAction.OpenWifiSettings, 0.96f)
                hasOn && hasOff -> TranslatedCommand(
                    CommandAction.Ambiguous("Do you want to turn Wi-Fi ON, OFF, or open Wi-Fi settings?"),
                    0.45f,
                )
                hasOn -> TranslatedCommand(CommandAction.SetWifi(enabled = true), 0.96f)
                hasOff -> TranslatedCommand(CommandAction.SetWifi(enabled = false), 0.96f)
                hasOpen -> TranslatedCommand(CommandAction.OpenWifiSettings, 0.90f)
                tokens.size == 1 -> TranslatedCommand(
                    CommandAction.Ambiguous("Specify: 'Wi-Fi on', 'Wi-Fi off', or 'Wi-Fi settings'."),
                    0.50f,
                )
                else -> TranslatedCommand(CommandAction.OpenWifiSettings, 0.80f)
            }
        }

        // 7. Flashlight / Torch (before brightness so "alo bondho koro" / "torch jalao" work accurately)
        parseFlashlightAction(normalized, tokens, number, hasOn, hasOff, hasUp, hasDown)?.let { return it }

        // 8. Auto-rotation
        if (matchesAny(tokens, ROTATE_WORDS)) {
            return when {
                hasOn && hasOff -> TranslatedCommand(
                    CommandAction.Ambiguous("Specify 'auto rotate on' or 'auto rotate off'."),
                    0.45f,
                )
                hasOn -> TranslatedCommand(CommandAction.SetAutoRotation(enabled = true), 0.94f)
                hasOff -> TranslatedCommand(CommandAction.SetAutoRotation(enabled = false), 0.94f)
                hasSettings || hasOpen -> TranslatedCommand(CommandAction.OpenSettings(SettingsSection.DISPLAY), 0.90f)
                else -> TranslatedCommand(
                    CommandAction.Ambiguous("Specify 'auto rotate on' or 'auto rotate off'."),
                    0.50f,
                )
            }
        }

        // 9. Screen share (must precede generic open/screen checks)
        if (isScreenShare(normalized, tokens)) {
            return if (hasStop || hasOff) {
                TranslatedCommand(CommandAction.StopScreenShare, 0.95f)
            } else {
                TranslatedCommand(CommandAction.StartScreenShare, 0.95f)
            }
        }

        // 10. On-demand UI element reading/typing (explicitly unsupported for privacy guarantee)
        if (isUiTextInputOrElementClick(normalized, tokens)) {
            return TranslatedCommand(
                CommandAction.UiElementInteractionUnsupported(
                    "UI text reading and element-tree interaction are disabled because window content retrieval is permanently turned off for privacy. Use coordinate gestures (tap/swipe/long press/scroll) instead.",
                ),
                0.90f,
            )
        }

        // 7. Accessibility gestures (swipe, long press, tap, scroll)
        parseSwipeGesture(digitNormalized, tokens)?.let { return it }
        parseLongPressGesture(digitNormalized, tokens)?.let { return it }
        parseTapGesture(digitNormalized, tokens)?.let { return it }
        parseScrollGesture(normalized, tokens)?.let { return it }

        // 8. Device lock
        if (matchesAny(tokens, LOCK_WORDS) && (
                matchesAny(tokens, DEVICE_WORDS) ||
                    matchesAny(tokens, SCREEN_WORDS) ||
                    hasOn || hasOpen || tokens.size <= 3
                )
        ) {
            return TranslatedCommand(CommandAction.LockDevice, 0.95f)
        }

        // 9. Screen timeout (e.g., "screen timeout 60s", "screen timeout 2 minutes")
        if (isScreenTimeoutQuery(normalized, tokens)) {
            val seconds = parseDurationSeconds(digitNormalized)
            return if (seconds != null) {
                TranslatedCommand(CommandAction.SetScreenTimeout(seconds), 0.94f)
            } else {
                TranslatedCommand(CommandAction.Ambiguous("Specify screen timeout duration (e.g., 'screen timeout 60s' or 'screen timeout 2 minutes')."), 0.45f)
            }
        }

        // 9b. Notification shade check before explicit audio stream so "open notifications" never hits volume
        if (isNotificationShadeQuery(normalized, tokens) &&
            number == null &&
            !matchesAny(tokens, VOLUME_WORDS) &&
            !matchesAny(tokens, MUTE_WORDS) &&
            !matchesAny(tokens, UNMUTE_WORDS) &&
            !hasUp &&
            !hasDown
        ) {
            return TranslatedCommand(CommandAction.OpenNotifications, 0.92f, translatorEngine = "hybrid-local-v4")
        }

        // 10. Audio / Volume (media, ringtone, notification, alarm, mute/unmute)
        val explicitStream = detectExplicitAudioStream(tokens)
        val hasUnmute = matchesAny(tokens, UNMUTE_WORDS)
        val hasMute = matchesAny(tokens, MUTE_WORDS) && !hasUnmute
        if (matchesAny(tokens, VOLUME_WORDS) || explicitStream != null || hasMute || hasUnmute) {
            return when {
                hasUnmute && explicitStream != null ->
                    TranslatedCommand(CommandAction.AdjustStreamVolume(explicitStream, VolumeDirection.UNMUTE), 0.95f)
                hasUnmute ->
                    TranslatedCommand(CommandAction.AdjustVolume(VolumeDirection.UNMUTE), 0.95f)
                hasMute && explicitStream != null ->
                    TranslatedCommand(CommandAction.AdjustStreamVolume(explicitStream, VolumeDirection.MUTE), 0.95f)
                hasMute ->
                    TranslatedCommand(CommandAction.AdjustVolume(VolumeDirection.MUTE), 0.95f)
                number != null && explicitStream != null ->
                    TranslatedCommand(CommandAction.SetStreamVolume(explicitStream, number), 0.96f)
                number != null ->
                    TranslatedCommand(CommandAction.SetVolume(number), 0.96f)
                matchesAny(tokens, UP_WORDS) && explicitStream != null ->
                    TranslatedCommand(CommandAction.AdjustStreamVolume(explicitStream, VolumeDirection.UP), 0.90f)
                matchesAny(tokens, UP_WORDS) ->
                    TranslatedCommand(CommandAction.AdjustVolume(VolumeDirection.UP), 0.90f)
                matchesAny(tokens, DOWN_WORDS) && explicitStream != null ->
                    TranslatedCommand(CommandAction.AdjustStreamVolume(explicitStream, VolumeDirection.DOWN), 0.90f)
                matchesAny(tokens, DOWN_WORDS) ->
                    TranslatedCommand(CommandAction.AdjustVolume(VolumeDirection.DOWN), 0.90f)
                hasSettings ->
                    TranslatedCommand(CommandAction.OpenSettings(SettingsSection.SOUND), 0.90f)
                else -> TranslatedCommand(
                    CommandAction.Unknown("Specify volume percentage (0-100), up, down, mute, or unmute."),
                    0.4f,
                )
            }
        }

        // 11. Brightness (percentage, relative up/down, dim, or settings)
        if (matchesAny(tokens, BRIGHTNESS_WORDS)) {
            return when {
                number != null -> TranslatedCommand(CommandAction.SetBrightness(number), 0.96f)
                hasUp -> TranslatedCommand(CommandAction.AdjustBrightness(VolumeDirection.UP), 0.92f)
                hasDown -> TranslatedCommand(CommandAction.AdjustBrightness(VolumeDirection.DOWN), 0.92f)
                hasSettings || hasOpen -> TranslatedCommand(CommandAction.OpenSettings(SettingsSection.DISPLAY), 0.90f)
                else -> TranslatedCommand(
                    CommandAction.Ambiguous("Specify brightness percentage (0-100), 'brightness up', or 'brightness down'."),
                    0.45f,
                )
            }
        }

        // 12. Uninstall request (official Android confirmation dialog — never silent!)
        parseUninstallAppAction(stripped, tokens)?.let { return it }

        // 13. Play Store listing / official install workflow
        parsePlayStoreAction(stripped, normalized, tokens)?.let { return it }

        // 14. Installed apps list (check before OpenApp!)
        if (isInstalledAppsQuery(normalized, tokens)) {
            return TranslatedCommand(CommandAction.ListInstalledApps, 0.95f)
        }

        // 15. App details / app permission settings (e.g., "youtube app permissions", "app details chrome")
        parseAppSettingsAction(stripped, normalized, tokens)?.let { return it }

        // 16. App search (e.g., "youtube khuje dao", "search chrome", "app ta khuje dao")
        parseSearchAppsAction(stripped, tokens)?.let { return it }

        // 17. Storage / Battery / Diagnostics (with settings route support)
        if (matchesAny(tokens, STORAGE_WORDS)) {
            return if (hasSettings) {
                TranslatedCommand(CommandAction.OpenSettings(SettingsSection.STORAGE), 0.94f)
            } else {
                TranslatedCommand(CommandAction.CheckStorage, 0.95f)
            }
        }
        if (matchesAny(tokens, BATTERY_WORDS)) {
            return if (hasSettings || normalized.contains("battery saver") || normalized.contains("power saver")) {
                TranslatedCommand(CommandAction.OpenSettings(SettingsSection.BATTERY), 0.94f)
            } else {
                TranslatedCommand(CommandAction.CheckBattery, 0.95f)
            }
        }
        if (matchesAny(tokens, DIAGNOSTICS_WORDS)) {
            return TranslatedCommand(CommandAction.CheckDiagnostics, 0.92f)
        }

        // 18. Navigation & system shade global actions
        if (matchesAny(tokens, RECENTS_WORDS) && tokens.size <= 4) {
            return TranslatedCommand(CommandAction.NavigateRecents, 0.92f)
        }
        if (isQuickSettingsQuery(normalized, tokens)) {
            return TranslatedCommand(CommandAction.OpenQuickSettings, 0.92f)
        }
        if (isNotificationShadeQuery(normalized, tokens)) {
            return TranslatedCommand(CommandAction.OpenNotifications, 0.90f)
        }
        if (matchesAny(tokens, BACK_WORDS) && tokens.size <= 4) {
            return TranslatedCommand(CommandAction.NavigateBack, 0.90f)
        }
        if (matchesAny(tokens, HOME_WORDS) && tokens.size <= 4) {
            return TranslatedCommand(CommandAction.NavigateHome, 0.90f)
        }

        // 19. Settings sections (including network, airplane mode, mobile data, hotspot, DND, dark mode)
        if (normalized.contains("airplane") || normalized.contains("aeroplane") || normalized.contains("flight mode") || normalized.contains("এয়ারপ্লেন") || normalized.contains("এয়ারপ্লেন")) {
            return TranslatedCommand(CommandAction.OpenSettings(SettingsSection.AIRPLANE_MODE), 0.94f)
        }
        if (normalized.contains("hotspot") || normalized.contains("tether") || normalized.contains("হটস্পট")) {
            return TranslatedCommand(CommandAction.OpenSettings(SettingsSection.HOTSPOT), 0.94f)
        }
        if (normalized.contains("mobile data") || normalized.contains("cellular data") || normalized.contains("মোবাইল ডাটা")) {
            return TranslatedCommand(CommandAction.OpenSettings(SettingsSection.MOBILE_DATA), 0.94f)
        }
        if (normalized.contains("do not disturb") || tokens.any { it == "dnd" } || normalized.contains("বিরক্ত করবেন না")) {
            return TranslatedCommand(CommandAction.OpenSettings(SettingsSection.DND), 0.93f)
        }
        if (normalized.contains("dark mode") || normalized.contains("night mode") || normalized.contains("dark theme") ||
            normalized.contains("light mode") || normalized.contains("ডার্ক মোড")
        ) {
            return TranslatedCommand(CommandAction.OpenSettings(SettingsSection.DARK_MODE), 0.92f)
        }
        if (hasSettings) {
            val section = when {
                matchesAny(tokens, NETWORK_WORDS) -> SettingsSection.NETWORK
                matchesAny(tokens, DISPLAY_WORDS) -> SettingsSection.DISPLAY
                matchesAny(tokens, SOUND_WORDS) -> SettingsSection.SOUND
                matchesAny(tokens, APPS_WORDS) -> SettingsSection.APPS
                matchesAny(tokens, ACCESSIBILITY_WORDS) -> SettingsSection.ACCESSIBILITY
                else -> SettingsSection.GENERAL
            }
            return TranslatedCommand(CommandAction.OpenSettings(section), 0.92f)
        }

        // 20. File operations (honestly unsupported for silent remote access; SAF picker lives in-app)
        if (matchesAny(tokens, FILE_WORDS)) {
            return TranslatedCommand(CommandAction.FileOperationUnsupported, 0.90f)
        }

        // 21. Ambiguous bare commands
        if ((hasOn || hasOff) && tokens.size <= 2 && number == null) {
            return TranslatedCommand(
                CommandAction.Ambiguous("Please specify what to turn on/off (e.g., 'Bluetooth on koro', 'Wi-Fi off koro', or 'torch jalao')."),
                0.35f,
            )
        }

        // 22. Open specific installed app (e.g. "YouTube open koro", "yt open koro", "open Chrome", "ইউটিউব খোলো")
        if (hasOpen || hasStart || hasOn) {
            extractAppQuery(stripped, tokens)?.let { appName ->
                return TranslatedCommand(CommandAction.OpenApp(appName), 0.90f)
            }
        }

        return TranslatedCommand(
            action = CommandAction.Unknown("Command not recognized. Send /help for supported commands (English / Bangla / Banglish)."),
            confidence = 0f,
        )
    }

    private fun parseTapGesture(digitNormalized: String, tokens: List<String>): TranslatedCommand? {
        if (!matchesAny(tokens, TAP_WORDS)) return null
        val nums = ALL_INT_REGEX.findAll(digitNormalized).mapNotNull { it.value.toIntOrNull() }.toList()
        if (nums.size < 2) {
            return TranslatedCommand(
                CommandAction.Ambiguous("Specify tap coordinates, e.g., 'tap 540 960'."),
                0.45f,
            )
        }
        return TranslatedCommand(CommandAction.GestureTap(x = nums[0], y = nums[1]), 0.94f)
    }

    private fun parseLongPressGesture(digitNormalized: String, tokens: List<String>): TranslatedCommand? {
        val isLongPress = digitNormalized.contains("long press") ||
            digitNormalized.contains("longpress") ||
            digitNormalized.contains("hold") ||
            digitNormalized.contains("লং প্রেস")
        if (!isLongPress) return null
        val nums = ALL_INT_REGEX.findAll(digitNormalized).mapNotNull { it.value.toIntOrNull() }.toList()
        if (nums.size < 2) {
            return TranslatedCommand(
                CommandAction.Ambiguous("Specify long-press coordinates, e.g., 'long press 540 960 800ms'."),
                0.45f,
            )
        }
        val durationMs = if (nums.size >= 3) nums[2].toLong() else 700L
        return TranslatedCommand(
            CommandAction.GestureLongPress(x = nums[0], y = nums[1], durationMs = durationMs),
            0.94f,
        )
    }

    private fun parseSwipeGesture(digitNormalized: String, tokens: List<String>): TranslatedCommand? {
        if (!matchesAny(tokens, SWIPE_WORDS)) return null
        val nums = ALL_INT_REGEX.findAll(digitNormalized).mapNotNull { it.value.toIntOrNull() }.toList()
        if (nums.size < 4) {
            // Support directional swipe like "swipe up/down/left/right"
            val dir = parseDirectionToken(tokens)
            if (dir != null) {
                return TranslatedCommand(CommandAction.GestureScroll(dir), 0.92f)
            }
            return TranslatedCommand(
                CommandAction.Ambiguous("Specify 4 swipe coordinates (x1 y1 x2 y2), e.g., 'swipe 540 1500 540 400' or a direction like 'swipe down'."),
                0.45f,
            )
        }
        val durationMs = if (nums.size >= 5) nums[4].toLong() else 350L
        return TranslatedCommand(
            CommandAction.GestureSwipe(
                x1 = nums[0],
                y1 = nums[1],
                x2 = nums[2],
                y2 = nums[3],
                durationMs = durationMs,
            ),
            0.94f,
        )
    }

    private fun parseScrollGesture(normalized: String, tokens: List<String>): TranslatedCommand? {
        if (!matchesAny(tokens, SCROLL_WORDS)) return null
        val dir = parseDirectionToken(tokens)
            ?: if (normalized.contains("নিচে")) ScrollDirection.DOWN
            else if (normalized.contains("উপরে")) ScrollDirection.UP
            else return TranslatedCommand(
                CommandAction.Ambiguous("Specify scroll direction: 'scroll up', 'scroll down', 'scroll left', or 'scroll right'."),
                0.45f,
            )
        return TranslatedCommand(CommandAction.GestureScroll(dir), 0.94f)
    }

    private fun parseDirectionToken(tokens: List<String>): ScrollDirection? = when {
        tokens.any { it in setOf("down", "niche", "নিচে") } -> ScrollDirection.DOWN
        tokens.any { it in setOf("up", "upore", "উপরে") } -> ScrollDirection.UP
        tokens.any { it in setOf("left", "bame", "বামে") } -> ScrollDirection.LEFT
        tokens.any { it in setOf("right", "dane", "ডানে") } -> ScrollDirection.RIGHT
        else -> null
    }

    private fun isUiTextInputOrElementClick(normalized: String, tokens: List<String>): Boolean =
        normalized.contains("type text") ||
            normalized.contains("enter text") ||
            normalized.contains("click button") ||
            normalized.contains("tap button") ||
            (tokens.firstOrNull() == "type" && tokens.size >= 2)

    private fun isScreenTimeoutQuery(normalized: String, tokens: List<String>): Boolean =
        normalized.contains("screen timeout") ||
            normalized.contains("sleep timeout") ||
            normalized.contains("auto lock") ||
            (matchesAny(tokens, SCREEN_WORDS) && tokens.any { it in setOf("timeout", "sleep") })

    private fun parseDurationSeconds(digitNormalized: String): Int? {
        val match = DURATION_REGEX.find(digitNormalized) ?: run {
            return extractPercentOrNumber(digitNormalized)
        }
        val value = match.groupValues[1].toIntOrNull() ?: return null
        val unit = match.groupValues[2].lowercase(Locale.ROOT)
        return when {
            unit.startsWith("m") -> value * 60
            else -> value
        }
    }

    private fun detectExplicitAudioStream(tokens: List<String>): AudioStream? = when {
        tokens.any { it in setOf("ringtone", "ring", "ringer", "রিংটোন") } -> AudioStream.RINGTONE
        tokens.any { it in setOf("notification", "notif", "নোটিফিকেশন") } -> AudioStream.NOTIFICATION
        tokens.any { it in setOf("alarm", "অ্যালার্ম") } -> AudioStream.ALARM
        tokens.any { it in setOf("media", "music", "মিডিয়া") } -> AudioStream.MEDIA
        else -> null
    }

    private fun isQuickSettingsQuery(normalized: String, tokens: List<String>): Boolean =
        normalized.contains("quick settings") ||
            normalized.contains("quick panel") ||
            (matchesAny(tokens, QUICK_WORDS) && matchesAny(tokens, SETTINGS_WORDS))

    private fun isNotificationShadeQuery(normalized: String, tokens: List<String>): Boolean =
        (normalized.contains("notification") && (normalized.contains("open") || normalized.contains("show") || normalized.contains("shade") || normalized.contains("panel"))) ||
            normalized.contains("নোটিফিকেশন প্যানেল")

    private fun parseAppSettingsAction(raw: String, normalized: String, tokens: List<String>): TranslatedCommand? {
        val isPermissions = normalized.contains("app permission") || normalized.contains("permissions for") ||
            (matchesAny(tokens, APPS_WORDS) && tokens.any { it in setOf("permission", "permissions") })
        val isDetails = normalized.contains("app info") || normalized.contains("app detail") || normalized.contains("app details")
        if (!isPermissions && !isDetails) return null
        val filtered = tokens.filterNot { tok ->
            tok in STOP_FILLER_WORDS ||
                tok in setOf("permission", "permissions", "info", "detail", "details", "for", "of") ||
                isFuzzyMatch(tok, OPEN_WORDS) ||
                isFuzzyMatch(tok, APPS_WORDS) ||
                isFuzzyMatch(tok, SETTINGS_WORDS)
        }
        val query = extractBanglaAlias(raw) ?: resolveAppAlias(filtered.joinToString(" ").trim())
        if (query.isBlank()) {
            return TranslatedCommand(CommandAction.OpenSettings(SettingsSection.APPS), 0.90f)
        }
        return if (isPermissions) {
            TranslatedCommand(CommandAction.OpenAppPermissions(query), 0.93f)
        } else {
            TranslatedCommand(CommandAction.OpenAppDetails(query), 0.93f)
        }
    }

    private fun parseFlashlightAction(
        normalized: String,
        tokens: List<String>,
        number: Int?,
        hasOn: Boolean,
        hasOff: Boolean,
        hasUp: Boolean,
        hasDown: Boolean,
    ): TranslatedCommand? {
        val isExplicitTorch = matchesAny(tokens, FLASHLIGHT_WORDS) ||
            normalized.contains("flash light")
        val hasLampWord = tokens.any { it in LAMP_WORDS }
        val hasLampVerbOn = tokens.any { it in TORCH_ON_VERBS }
        val hasLampVerbOff = tokens.any { it in TORCH_OFF_VERBS }
        val hasBrightnessContext = number != null || hasUp || hasDown ||
            tokens.any { it in setOf("brightness", "brightnes", "britness", "screen", "display", "ব্রাইটনেস", "স্ক্রিন") }

        val shouldHandleAsTorch = isExplicitTorch ||
            (hasLampWord && !hasBrightnessContext && (hasLampVerbOn || hasLampVerbOff || hasOn || hasOff))

        if (!shouldHandleAsTorch) return null

        val turnOn = hasLampVerbOn || hasOn
        val turnOff = hasLampVerbOff || hasOff
        return when {
            turnOn && turnOff -> TranslatedCommand(
                CommandAction.Ambiguous("Specify 'torch on' or 'torch off'."),
                0.45f,
            )
            turnOn -> TranslatedCommand(CommandAction.SetFlashlight(enabled = true), 0.95f)
            turnOff -> TranslatedCommand(CommandAction.SetFlashlight(enabled = false), 0.94f)
            else -> TranslatedCommand(
                CommandAction.Ambiguous("Specify 'torch on' ('torch jalao') or 'torch off' ('alo bondho koro')."),
                0.50f,
            )
        }
    }

    private fun parseUninstallAppAction(raw: String, tokens: List<String>): TranslatedCommand? {
        val isUninstall = tokens.any { tok ->
            tok != "install" && tok != "ইনস্টল" &&
                (tok in UNINSTALL_WORDS || isFuzzyMatch(tok, UNINSTALL_WORDS))
        }
        if (!isUninstall) return null
        val filtered = tokens.filterNot { tok ->
            tok in STOP_FILLER_WORDS ||
                tok in UNINSTALL_WORDS ||
                tok in INSTALL_FILLER_WORDS ||
                isFuzzyMatch(tok, UNINSTALL_WORDS) ||
                isFuzzyMatch(tok, APPS_WORDS)
        }
        val query = extractBanglaAlias(raw) ?: resolveAppAlias(filtered.joinToString(" ").trim())
        if (query.isBlank() || query in GENERIC_APP_PLACEHOLDERS) {
            return TranslatedCommand(
                CommandAction.Ambiguous("Which app do you want to uninstall? Example: 'facebook uninstall korte chai'."),
                0.45f,
            )
        }
        return TranslatedCommand(
            action = CommandAction.RequestUninstallApp(query),
            confidence = 0.93f,
            requiresConfirmation = true,
        )
    }

    private fun parsePlayStoreAction(raw: String, normalized: String, tokens: List<String>): TranslatedCommand? {
        val mentionsPlayStore = normalized.contains("play store") ||
            normalized.contains("playstore") ||
            normalized.contains("প্লে স্টোর")
        val mentionsInstall = tokens.any { tok -> tok in setOf("install", "download", "ইনস্টল", "ডাউনলোড") }
        if (!mentionsPlayStore && !mentionsInstall) return null

        val filtered = tokens.filterNot { tok ->
            tok in STOP_FILLER_WORDS ||
                tok in INSTALL_FILLER_WORDS ||
                tok in setOf("play", "store", "playstore", "install", "download", "প্লে", "স্টোর", "ইনস্টল", "ডাউনলোড", "e", "te", "থেকে", "এ") ||
                isFuzzyMatch(tok, OPEN_WORDS) ||
                isFuzzyMatch(tok, APPS_WORDS)
        }
        val query = extractBanglaAlias(raw) ?: resolveAppAlias(filtered.joinToString(" ").trim())
        if (query.isBlank() || query in GENERIC_APP_PLACEHOLDERS) {
            return TranslatedCommand(
                CommandAction.OpenPlayStore(""),
                0.90f,
            )
        }
        return TranslatedCommand(CommandAction.OpenPlayStore(query), 0.93f)
    }

    private fun parseSearchAppsAction(raw: String, tokens: List<String>): TranslatedCommand? {
        val isSearch = tokens.any { tok -> tok in SEARCH_WORDS }
        if (!isSearch) return null
        val filtered = tokens.filterNot { tok ->
            tok in STOP_FILLER_WORDS ||
                tok in SEARCH_WORDS ||
                tok in DEVICE_WORDS ||
                tok in setOf("e", "te", "এ", "তে") ||
                isFuzzyMatch(tok, APPS_WORDS)
        }
        val query = extractBanglaAlias(raw) ?: resolveAppAlias(filtered.joinToString(" ").trim())
        if (query.isBlank() || query in GENERIC_APP_PLACEHOLDERS) {
            return TranslatedCommand(
                CommandAction.Ambiguous("Which app should I search for? Example: 'youtube khuje dao'."),
                0.50f,
            )
        }
        return TranslatedCommand(CommandAction.SearchApps(query), 0.92f)
    }

    private fun isEmergencyStop(normalized: String, tokens: List<String>): Boolean =
        normalized.contains("emergency stop") ||
            normalized.contains("stop all") ||
            normalized.contains("abort all") ||
            normalized.contains("জরুরি বন্ধ") ||
            tokens.singleOrNull() in setOf("abort", "emergency")

    private fun isDisconnectCommand(normalized: String, tokens: List<String>): Boolean =
        normalized.contains("disconnect") ||
            normalized.contains("unlink bot") ||
            normalized.contains("logout bot") ||
            normalized.contains("ডিসকানেক্ট") ||
            tokens.singleOrNull() in setOf("disconnect", "unlink")

    private fun isConversationalChat(normalized: String, tokens: List<String>): Boolean {
        if (normalized in CONVERSATIONAL_EXACT_PHRASES) return true
        val hasActionCue = tokens.any {
            it in ON_WORDS || it in OFF_WORDS || it in OPEN_WORDS || it in SEARCH_WORDS ||
                it in UNINSTALL_WORDS || it in BLUETOOTH_WORDS || it in WIFI_WORDS ||
                it in VOLUME_WORDS || it in BRIGHTNESS_WORDS || it in FLASHLIGHT_WORDS ||
                it in BATTERY_WORDS || it in STORAGE_WORDS || it in SETTINGS_WORDS ||
                it in LOCK_WORDS || it in DIAGNOSTICS_WORDS || it in setOf("disconnect", "install", "help", "share")
        }
        if (hasActionCue) return false
        return CONVERSATIONAL_SUBSTRINGS.any { normalized.contains(it) }
    }

    private fun detectCompoundOrContradictoryCommand(normalized: String, tokens: List<String>): String? {
        val hasConjunction = tokens.any { it in COMPOUND_CONJUNCTIONS }
        if (!hasConjunction) return null

        val distinctDomains = buildList {
            if (matchesAny(tokens, WIFI_WORDS)) add("Wi-Fi")
            if (matchesAny(tokens, BLUETOOTH_WORDS)) add("Bluetooth")
            if (matchesAny(tokens, FLASHLIGHT_WORDS)) add("Flashlight")
            if (matchesAny(tokens, ROTATE_WORDS)) add("Auto-rotation")
            if (matchesAny(tokens, VOLUME_WORDS)) add("Volume")
            if (matchesAny(tokens, BRIGHTNESS_WORDS)) add("Brightness")
            if (tokens.any { it in UNINSTALL_WORDS }) add("Uninstall")
            if (tokens.any { it in setOf("install", "download") }) add("Install")
        }
        val hasOn = matchesAny(tokens, ON_WORDS)
        val hasOff = matchesAny(tokens, OFF_WORDS)

        if (distinctDomains.size >= 2) {
            return "Multiple commands detected (${distinctDomains.joinToString(" + ")}). Please send one command at a time for safety."
        }
        if (distinctDomains.size == 1 && hasOn && hasOff) {
            return "Contradictory command detected for ${distinctDomains.first()} (both ON and OFF). Please send a single clear command."
        }
        return null
    }

    private fun isRepeatLastCommand(normalized: String, tokens: List<String>): Boolean =
        normalized.contains("ager command") ||
            normalized.contains("abar koro") ||
            normalized.contains("repeat last") ||
            normalized.contains("repeat command") ||
            normalized.contains("run again") ||
            normalized.contains("আগের কমান্ড") ||
            normalized.contains("আবার করো") ||
            tokens.singleOrNull() in setOf("repeat", "again")

    private fun isPermissionStatusQuery(normalized: String, tokens: List<String>): Boolean =
        normalized.contains("permission status") ||
            normalized.contains("check permission") ||
            normalized.contains("permissions check") ||
            normalized.contains("অনুমতি অবস্থা") ||
            (tokens.any { it in setOf("permission", "permissions", "অনুমতি") } &&
                tokens.any { it in setOf("status", "check", "ready", "readiness", "অবস্থা") })

    private fun isConnectionStatusQuery(normalized: String, tokens: List<String>): Boolean =
        normalized.contains("connection status") ||
            normalized.contains("bot status") ||
            normalized.contains("online acho") ||
            normalized.contains("are you online") ||
            tokens.singleOrNull() in setOf("ping", "connection")

    private fun isCommandHistoryQuery(normalized: String, tokens: List<String>): Boolean =
        normalized.contains("command history") ||
            normalized.contains("last commands") ||
            normalized.contains("recent commands") ||
            normalized.contains("কমান্ড হিস্ট্রি") ||
            tokens.singleOrNull() == "history"

    private fun extractNamedLevel(tokens: List<String>): Int? = when {
        tokens.any { it in setOf("max", "maximum", "full", "সম্পূর্ণ", "ফুল") } -> 100
        tokens.any { it in setOf("half", "অর্ধেক") } -> 50
        tokens.any { it in setOf("min", "minimum") } -> 10
        else -> null
    }

    private fun normalizePhrases(cleaned: String): String {
        var result = " $cleaned "
        for ((pattern, replacement) in PHRASE_NORMALIZATIONS) {
            result = result.replace(" $pattern ", " $replacement ")
        }
        return result.trim().replace(WHITESPACE_REGEX, " ")
    }

    private fun normalizeBanglishToken(token: String): String {
        val collapsed = if (isAscii(token) && token.length >= 3) {
            REPEATED_CHAR_REGEX.replace(token, "$1")
        } else {
            token
        }
        return BANGLISH_NORMALIZATIONS[collapsed] ?: collapsed
    }

    private fun resolveAppAlias(candidate: String): String {
        val lower = candidate.trim().lowercase(Locale.ROOT)
        return APP_ALIASES[lower] ?: lower
    }

    private fun detectProhibitedCategory(normalized: String, tokens: List<String>): String? = when {
        matchesAny(tokens, SMS_WORDS) -> "SMS"
        matchesAny(tokens, CONTACT_WORDS) -> "Contacts"
        matchesAny(tokens, CALL_LOG_WORDS) || normalized.contains("call log") || normalized.contains("call history") -> "Call Logs"
        matchesAny(tokens, PHOTO_VIDEO_WORDS) -> "Photos & Videos"
        tokens.any { it !in ROTATE_WORDS && isFuzzyMatch(it, LOCATION_WORDS) } -> "Location"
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
            (matchesAny(tokens, SCREEN_WORDS) && matchesAny(tokens, SHARE_WORDS))

    private fun isInstalledAppsQuery(normalized: String, tokens: List<String>): Boolean =
        (matchesAny(tokens, APPS_WORDS) && matchesAny(tokens, SHOW_LIST_WORDS)) ||
            normalized.contains("installed app") ||
            normalized.contains("ইনস্টল করা অ্যাপ")

    private fun extractBanglaAlias(raw: String): String? {
        for ((bangla, english) in BANGLA_APP_ALIASES) {
            if (raw.contains(bangla)) return english
        }
        return null
    }

    private fun extractAppQuery(raw: String, tokens: List<String>): String? {
        extractBanglaAlias(raw)?.let { return it }
        val filtered = tokens.filterNot { tok ->
            tok in STOP_FILLER_WORDS || isFuzzyMatch(tok, OPEN_WORDS) || isFuzzyMatch(tok, ON_WORDS) || isFuzzyMatch(tok, START_WORDS)
        }
        val candidate = resolveAppAlias(filtered.joinToString(" ").trim())
        if (candidate.isBlank() || candidate.length > 40) return null
        if (candidate in GENERIC_APP_PLACEHOLDERS) return null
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
        val LEADING_COMMAND_PREFIX_REGEX = Regex("""^/(?:cmd|command)\s+""", RegexOption.IGNORE_CASE)
        val PUNCTUATION_REGEX = Regex("""[.,!?;:/\\"'()\[\]{}%_+\-]+""")
        val WHITESPACE_REGEX = Regex("""\s+""")
        val REPEATED_CHAR_REGEX = Regex("""([a-z])\1{2,}""")
        val NUMBER_REGEX = Regex("""(-?\d{1,3})""")
        val ALL_INT_REGEX = Regex("""-?\d{1,5}""")
        val DURATION_REGEX = Regex("""(\d{1,4})\s*(s|sec|secs|second|seconds|m|min|mins|minute|minutes)\b""")

        val BLUETOOTH_WORDS = setOf("bluetooth", "blutooth", "blututh", "blutoot", "blutut", "ব্লুটুথ", "ব্লটুথ")
        val WIFI_WORDS = setOf("wifi", "wifii", "waifi", "wifai", "wyfi", "waifai", "wi-fi", "ওয়াইফাই", "ওয়াইফাই", "ওয়াই")
        val NETWORK_WORDS = setOf("network", "internet", "mobile", "cellular", "নেটওয়ার্ক", "ইন্টারনেট")
        val VOLUME_WORDS = setOf("volume", "volum", "sound", "audio", "awaj", "ভলিউম", "সাউন্ড", "আওয়াজ", "আওয়াজ")
        val BRIGHTNESS_WORDS = setOf("brightness", "brightnes", "britness", "bright", "brighness", "light", "alo", "ব্রাইটনেস", "আলো")
        val FLASHLIGHT_WORDS = setOf("torch", "flashlight", "flash", "torc", "টর্চ", "ফ্ল্যাশলাইট", "ফ্ল্যাশ")
        val LAMP_WORDS = setOf("light", "alo", "লাইট", "আলো")
        val TORCH_ON_VERBS = setOf("jalao", "jalau", "jalai", "jala", "jwalao", "jwalau", "jwalo", "jalo", "জ্বালাও", "জ্বালো")
        val TORCH_OFF_VERBS = setOf("nibhao", "niva", "nivao", "নেভাও", "নিভাও")
        val ROTATE_WORDS = setOf("rotate", "rotation", "রোটেট", "রোটেশন")
        val SHARE_WORDS = setOf("share", "shere", "shair", "sharing", "cast", "শেয়ার", "শেয়ার")
        val SEARCH_WORDS = setOf("search", "find", "khuje", "khujo", "khuja", "খুঁজে", "খোঁজো", "সার্চ")
        val UNINSTALL_WORDS = setOf("uninstall", "uninstal", "remove", "delete", "আনইনস্টল")
        val INSTALL_FILLER_WORDS = setOf("korte", "chai", "lagbe", "please", "করতে", "চাই", "লাগবে")
        val SETTINGS_WORDS = setOf("settings", "setting", "seting", "setings", "সেটিংস", "সেটিং")
        val QUICK_WORDS = setOf("quick", "কুইক")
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
        val RECENTS_WORDS = setOf("recents", "recent", "overview", "multitask", "রিসেন্ট")
        val TAP_WORDS = setOf("tap", "click", "press", "touch", "ট্যাপ", "ক্লিক")
        val SWIPE_WORDS = setOf("swipe", "drag", "সোয়াইপ", "সওয়াইপ")
        val SCROLL_WORDS = setOf("scroll", "স্ক্রল")
        val FILE_WORDS = setOf("file", "files", "folder", "ফাইল", "ফোল্ডার")

        val ON_WORDS = setOf("on", "enable", "chalu", "calu", "start", "চালু", "অন")
        val OFF_WORDS = setOf("off", "disable", "bondho", "bondo", "close", "বন্ধ", "অফ")
        val OPEN_WORDS = setOf("open", "opn", "launch", "kholo", "kolo", "khule", "খোলো", "খুলো", "ওপেন")
        val START_WORDS = setOf("start", "begin", "shuru", "suru", "শুরু")
        val STOP_WORDS = setOf("stop", "end", "bondho", "off", "বন্ধ", "থামাও")
        val MUTE_WORDS = setOf("mute", "silent", "মিউট", "সাইলেন্ট")
        val UNMUTE_WORDS = setOf("unmute", "unsilent", "আনমিউট")
        val UP_WORDS = setOf("up", "increase", "barao", "barai", "bara", "high", "বাড়াও", "বাড়াও")
        val DOWN_WORDS = setOf("down", "decrease", "reduce", "dim", "komao", "komai", "koma", "low", "কমাও")

        val SMS_WORDS = setOf("sms", "message", "messages", "otp", "মেসেজ", "এসএমএস")
        val CONTACT_WORDS = setOf("contact", "contacts", "phonebook", "কন্টাক্ট", "নম্বর")
        val CALL_LOG_WORDS = setOf("calllog", "calllogs", "কললগ")
        val PHOTO_VIDEO_WORDS = setOf("photo", "photos", "gallery", "video", "videos", "ছবি", "গ্যালারি", "ভিডিও")
        val LOCATION_WORDS = setOf("location", "gps", "লোকেশন")
        val CAMERA_WORDS = setOf("camera", "ক্যামেরা")
        val MIC_WORDS = setOf("mic", "microphone", "record", "মাইক", "মাইক্রোফোন", "রেকর্ড")

        val STOP_FILLER_WORDS = setOf(
            "koro", "kore", "dao", "daw", "do", "please", "pls", "plz", "the", "my", "amar", "app", "karo",
            "ta", "ti", "er", "foner", "phoner", "bolo", "bol", "ebar", "gula", "gulo", "sob",
            "করো", "করে", "দাও", "যান", "যাও", "একটু", "ফোনে", "বলো", "গুলো", "গুলা", "সব",
        )

        val GENERIC_APP_PLACEHOLDERS = setOf(
            "it", "this", "that", "phone", "device", "screen", "setting", "settings", "app", "apps",
        )

        val PHRASE_NORMALIZATIONS = listOf(
            "blu tut" to "bluetooth",
            "blu tooth" to "bluetooth",
            "blue tooth" to "bluetooth",
            "wi fi" to "wifi",
            "flash light" to "flashlight",
            "screen shere" to "screen share",
            "screen shair" to "screen share",
            "whats app" to "whatsapp",
            "you tube" to "youtube",
            "face book" to "facebook",
            "ber koro" to "khuje",
            "ber kore" to "khuje",
            "ber kro" to "khuje",
            "airplane mod" to "airplane mode",
            "aeroplane mode" to "airplane mode",
        )

        val BANGLISH_NORMALIZATIONS = mapOf(
            "kro" to "koro",
            "kr" to "koro",
            "bndo" to "bondho",
            "bnd" to "bondho",
            "chlu" to "chalu",
            "clu" to "chalu",
            "parsant" to "percent",
            "parcent" to "percent",
            "parsent" to "percent",
            "pct" to "percent",
            "shere" to "share",
            "shair" to "share",
            "skrin" to "screen",
            "foner" to "phone",
            "phoner" to "phone",
            "btry" to "battery",
            "bt" to "bluetooth",
            "vol" to "volume",
            "brt" to "brightness",
        )

        val APP_ALIASES = mapOf(
            "yt" to "youtube",
            "youtub" to "youtube",
            "yotube" to "youtube",
            "utube" to "youtube",
            "fb" to "facebook",
            "facbook" to "facebook",
            "fecebook" to "facebook",
            "wa" to "whatsapp",
            "whatsap" to "whatsapp",
            "watsapp" to "whatsapp",
            "ig" to "instagram",
            "insta" to "instagram",
            "instgram" to "instagram",
            "tg" to "telegram",
            "telegran" to "telegram",
            "gm" to "gmail",
            "gmal" to "gmail",
            "chrom" to "chrome",
            "calc" to "calculator",
            "calcultor" to "calculator",
            "calculater" to "calculator",
            "cal" to "calendar",
            "playstore" to "play store",
            "map" to "maps",
        )

        val COMPOUND_CONJUNCTIONS = setOf("and", "then", "ebong", "ar", "এবং", "আর")

        val CONVERSATIONAL_EXACT_PHRASES = setOf(
            "hi", "hello", "hey", "assalamu alaikum", "salam", "nomoshkar",
            "kmn aso", "kemon acho", "kemon aso", "vlo asi", "bhalo achi", "valo achi",
            "tmi koi", "tumi koi", "ki koro", "ki khobor", "how are you", "i am fine",
            "good morning", "good night", "good afternoon", "thank you", "thanks", "dhonnobad",
            "bye", "ok", "okay", "accha", "thik ache", "nice", "great",
        )

        val CONVERSATIONAL_SUBSTRINGS = listOf(
            "kmn aso", "kemon acho", "kemon aso", "vlo asi", "bhalo achi", "valo achi",
            "ki khobor", "how are you", "good morning", "good night", "thank you",
            "assalamu alaikum", "tmi kmn", "ami bhalo", "ami valo",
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
            "প্লে স্টোর" to "play store",
        )
    }
}
