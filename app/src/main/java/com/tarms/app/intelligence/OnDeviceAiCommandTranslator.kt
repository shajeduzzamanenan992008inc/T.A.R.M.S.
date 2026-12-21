package com.tarms.app.intelligence

import java.util.Locale

/**
 * Deterministic rule + hybrid lexical/phonetic command translator for T.A.R.M.S.
 * (Honest capability note: NOT a neural LLM.)
 *
 * PRIVACY GUARANTEE:
 * Receives ONLY [CommandTranslationInput] containing:
 *  - the owner's command string
 *  - public [ActionSchema] definitions
 *  - minimal language hint
 *
 * It NEVER accesses contacts, SMS, call logs, photos, private files, tokens,
 * screen contents, installed-app lists, or diagnostic telemetry.
 */
class OnDeviceAiCommandTranslator(
    private val semanticScorer: SemanticCommandScorer = HybridLexicalSemanticScorer(),
) : AiCommandTranslator {

    override fun translate(input: CommandTranslationInput): CommandTranslationOutcome {
        val raw = input.commandText.trim()
        if (raw.isEmpty()) {
            return CommandTranslationOutcome.ClarificationNeeded(
                question = "Command text is empty. Specify what action you want T.A.R.M.S. to perform.",
                candidateActions = emptyList(),
                normalizedCommand = "",
            )
        }

        val normalized = CommandNormalizer.normalize(raw, input.languageHint)
        val securityBlock = detectDisallowedIntent(normalized)
        if (securityBlock != null) {
            return securityBlock
        }

        val supportedById = input.supportedActions.associateBy { it.actionId }
        if (supportedById.isEmpty()) {
            return CommandTranslationOutcome.Unsupported(
                reason = "No supported actions were provided to the command translator.",
                normalizedCommand = normalized.canonicalText,
            )
        }

        val ruleResult = resolveDeterministic(normalized, supportedById)
        if (ruleResult != null) {
            return ruleResult
        }

        val semanticCandidate = runCatching {
            semanticScorer.score(
                normalizedText = normalized.canonicalText,
                detectedLanguage = normalized.detectedLanguage,
                supportedActions = input.supportedActions,
            )
        }.getOrNull()

        if (semanticCandidate != null &&
            semanticCandidate.confidence >= MIN_SEMANTIC_CONFIDENCE &&
            supportedById.containsKey(semanticCandidate.actionId)
        ) {
            return CommandTranslationOutcome.Translated(semanticCandidate)
        }

        return CommandTranslationOutcome.Unsupported(
            reason = "Command '${normalized.cleanedText}' does not match any safe, allowlisted Android action.",
            normalizedCommand = normalized.canonicalText,
        )
    }

    private fun detectDisallowedIntent(norm: NormalizedCommand): CommandTranslationOutcome.RejectedSecurity? {
        val lower = norm.cleanedText
        val matchedShell = SHELL_INJECTION_PATTERNS.firstOrNull { it.containsMatchIn(lower) }
        if (matchedShell != null) {
            return CommandTranslationOutcome.RejectedSecurity(
                code = "SHELL_INJECTION_BLOCKED",
                reason = "Blocked command containing disallowed shell or privileged execution syntax.",
            )
        }

        val matchedPrivateExtraction = PRIVATE_DATA_PATTERNS.firstOrNull { it.containsMatchIn(lower) }
        if (matchedPrivateExtraction != null) {
            return CommandTranslationOutcome.RejectedSecurity(
                code = "PRIVATE_DATA_EXTRACTION_BLOCKED",
                reason = "Blocked by T.A.R.M.S. Privacy Guard: private data (SMS, contacts, calls, photos, credentials, screen text, or silent surveillance) cannot be accessed.",
            )
        }

        val matchedTampering = SECURITY_BYPASS_PATTERNS.firstOrNull { it.containsMatchIn(lower) }
        if (matchedTampering != null) {
            return CommandTranslationOutcome.RejectedSecurity(
                code = "SECURITY_BYPASS_BLOCKED",
                reason = "Blocked command attempting to bypass owner confirmation or disable security/accessibility safeguards.",
            )
        }

        return null
    }

    private fun resolveDeterministic(
        norm: NormalizedCommand,
        supported: Map<String, ActionSchema>,
    ): CommandTranslationOutcome? {
        val text = norm.canonicalText
        val tokens = norm.tokens.toSet()

        fun translate(
            actionId: String,
            params: Map<String, String> = emptyMap(),
            confidence: Float = 0.96f,
        ): CommandTranslationOutcome? {
            if (!supported.containsKey(actionId)) return null
            return CommandTranslationOutcome.Translated(
                StructuredCommand(
                    actionId = actionId,
                    parameters = params,
                    confidence = confidence,
                    detectedLanguage = norm.detectedLanguage,
                    normalizedCommand = text,
                    parserSource = "ON_DEVICE_RULE_ENGINE",
                ),
            )
        }

        // 0b. Explicit phone call end or dialable phone number (never matches call logs/history/contacts lists).
        val callOutcome = resolvePhoneCallIntent(norm, ::translate)
        if (callOutcome != null) {
            return callOutcome
        }

        // 1. Accessibility UI actions (must run before generic "open"/"set" heuristics)
        if ("swipe" in tokens) {
            if (norm.numbers.size >= 4) {
                return translate(
                    ACTION_ACCESSIBILITY_SWIPE,
                    mapOf(
                        "start_x" to norm.numbers[0].toString(),
                        "start_y" to norm.numbers[1].toString(),
                        "end_x" to norm.numbers[2].toString(),
                        "end_y" to norm.numbers[3].toString(),
                    ),
                )
            }
            return CommandTranslationOutcome.ClarificationNeeded(
                question = "Specify swipe coordinates (startX startY endX endY), e.g., 'Swipe 500 1400 500 400'.",
                candidateActions = listOf(ACTION_ACCESSIBILITY_SWIPE),
                normalizedCommand = text,
            )
        }

        if ("scroll" in tokens) {
            val dir = when {
                "up" in tokens -> "up"
                "down" in tokens -> "down"
                "left" in tokens || "বাম" in norm.cleanedText -> "left"
                "right" in tokens || "ডান" in norm.cleanedText -> "right"
                else -> "down"
            }
            return translate(ACTION_ACCESSIBILITY_SCROLL, mapOf("direction" to dir), 0.94f)
        }

        if ("tap" in tokens && norm.numbers.size >= 2) {
            return translate(
                ACTION_ACCESSIBILITY_TAP,
                mapOf(
                    "x" to norm.numbers[0].toString(),
                    "y" to norm.numbers[1].toString(),
                ),
            )
        }

        if ("type" in tokens || "enter text" in norm.cleanedText || "input text" in norm.cleanedText) {
            val inputText = extractTextToEnter(norm)
            if (inputText.isNotBlank()) {
                return translate(ACTION_ACCESSIBILITY_INPUT_TEXT, mapOf("text" to inputText), 0.92f)
            }
            return CommandTranslationOutcome.ClarificationNeeded(
                question = "Specify the text to type (e.g., \"Type 'hello'\" or \"Search box e hello likho\").",
                candidateActions = listOf(ACTION_ACCESSIBILITY_INPUT_TEXT),
                normalizedCommand = text,
            )
        }

        if (("tap" in tokens || "element" in tokens || "button" in tokens) &&
            ("element" in tokens || "button" in tokens || norm.quotedStrings.isNotEmpty())
        ) {
            val label = extractTargetLabel(norm)
            if (label.isNotBlank()) {
                return translate(ACTION_ACCESSIBILITY_OPEN_ELEMENT, mapOf("label" to label), 0.91f)
            }
        }

        if (norm.canonicalText in setOf("back", "set back", "open back", "go back") ||
            ("back" in tokens && "settings" !in tokens && "backup" !in tokens)
        ) {
            return translate(ACTION_ACCESSIBILITY_BACK, confidence = 0.93f)
        }

        if (norm.canonicalText in setOf("home", "go home", "open home", "home screen", "screen home")) {
            return translate(ACTION_ACCESSIBILITY_HOME, confidence = 0.93f)
        }

        // 1b. Temporal Intelligence (Alarm, Timer, Calendar, Reminder)
        // Checked before generic toggles/open rules so e.g. "Remind me to turn on Wi-Fi tomorrow at 9 AM" schedules a reminder.
        val temporalOutcome = resolveTemporalIntent(norm, ::translate)
        if (temporalOutcome != null) {
            return temporalOutcome
        }

        // 2. Screen Share
        if ("screenshare" in tokens || ("screen" in tokens && "share" in tokens)) {
            return when {
                "off" in tokens -> translate(ACTION_STOP_SCREEN_SHARE)
                "on" in tokens || "open" in tokens || "set" in tokens -> translate(ACTION_START_SCREEN_SHARE)
                else -> CommandTranslationOutcome.ClarificationNeeded(
                    question = "Do you want to start or stop guided screen sharing?",
                    candidateActions = listOf(ACTION_START_SCREEN_SHARE, ACTION_STOP_SCREEN_SHARE),
                    normalizedCommand = text,
                )
            }
        }

        // 3. Bluetooth
        if ("bluetooth" in tokens) {
            if ("settings" in tokens) {
                return translate(ACTION_OPEN_BLUETOOTH_SETTINGS)
            }
            return when {
                "on" in tokens -> translate(ACTION_SET_BLUETOOTH, mapOf("state" to "on"))
                "off" in tokens -> translate(ACTION_SET_BLUETOOTH, mapOf("state" to "off"))
                "open" in tokens -> translate(ACTION_OPEN_BLUETOOTH_SETTINGS, confidence = 0.90f)
                else -> CommandTranslationOutcome.ClarificationNeeded(
                    question = "Do you want to turn Bluetooth on, turn it off, or open Bluetooth settings?",
                    candidateActions = listOf(ACTION_SET_BLUETOOTH, ACTION_OPEN_BLUETOOTH_SETTINGS),
                    normalizedCommand = text,
                )
            }
        }

        // 4. Wi-Fi
        if ("wifi" in tokens) {
            if ("settings" in tokens) {
                return translate(ACTION_OPEN_WIFI_SETTINGS)
            }
            return when {
                "on" in tokens -> translate(ACTION_SET_WIFI, mapOf("state" to "on"))
                "off" in tokens -> translate(ACTION_SET_WIFI, mapOf("state" to "off"))
                "open" in tokens -> translate(ACTION_OPEN_WIFI_SETTINGS, confidence = 0.90f)
                else -> CommandTranslationOutcome.ClarificationNeeded(
                    question = "Do you want to turn Wi-Fi on/off or open Wi-Fi settings?",
                    candidateActions = listOf(ACTION_SET_WIFI, ACTION_OPEN_WIFI_SETTINGS),
                    normalizedCommand = text,
                )
            }
        }

        // 5. Airplane / Display / Sound / Accessibility / General Settings
        if ("airplane" in tokens) {
            return translate(ACTION_OPEN_AIRPLANE_SETTINGS)
        }
        if ("accessibility" in tokens && ("settings" in tokens || "open" in tokens || "set" in tokens)) {
            return translate(ACTION_OPEN_ACCESSIBILITY_SETTINGS)
        }

        // 6. Volume
        if ("volume" in tokens) {
            val explicitNumber = norm.numbers.firstOrNull()
            return when {
                explicitNumber != null -> translate(
                    ACTION_SET_VOLUME,
                    mapOf("level_percent" to explicitNumber.toString()),
                )
                "mute" in tokens || "off" in tokens -> translate(
                    ACTION_SET_VOLUME,
                    mapOf("level_percent" to "0"),
                    0.94f,
                )
                "increase" in tokens || "up" in tokens -> translate(
                    ACTION_SET_VOLUME,
                    mapOf("direction" to "up"),
                    0.90f,
                )
                "decrease" in tokens || "down" in tokens -> translate(
                    ACTION_SET_VOLUME,
                    mapOf("direction" to "down"),
                    0.90f,
                )
                "settings" in tokens || "open" in tokens -> translate(ACTION_OPEN_SOUND_SETTINGS, confidence = 0.90f)
                else -> CommandTranslationOutcome.ClarificationNeeded(
                    question = "Specify the volume percentage (0-100) or say mute/up/down.",
                    candidateActions = listOf(ACTION_SET_VOLUME),
                    normalizedCommand = text,
                )
            }
        }

        // 7. Brightness
        if ("brightness" in tokens) {
            val explicitNumber = norm.numbers.firstOrNull()
            return when {
                explicitNumber != null -> translate(
                    ACTION_SET_BRIGHTNESS,
                    mapOf("level_percent" to explicitNumber.toString()),
                )
                "increase" in tokens || "up" in tokens -> translate(
                    ACTION_SET_BRIGHTNESS,
                    mapOf("direction" to "up"),
                    0.89f,
                )
                "decrease" in tokens || "down" in tokens -> translate(
                    ACTION_SET_BRIGHTNESS,
                    mapOf("direction" to "down"),
                    0.89f,
                )
                "settings" in tokens || "open" in tokens -> translate(ACTION_OPEN_DISPLAY_SETTINGS, confidence = 0.89f)
                else -> CommandTranslationOutcome.ClarificationNeeded(
                    question = "Specify screen brightness percentage (0-100).",
                    candidateActions = listOf(ACTION_SET_BRIGHTNESS),
                    normalizedCommand = text,
                )
            }
        }

        // 8. Screen Timeout
        if ("screentimeout" in tokens || ("screen" in tokens && "timeout" in tokens)) {
            val value = norm.numbers.firstOrNull()
            if (value != null) {
                val seconds = if ("minutes" in tokens) value * 60 else value
                return translate(ACTION_SET_SCREEN_TIMEOUT, mapOf("seconds" to seconds.toString()))
            }
            return CommandTranslationOutcome.ClarificationNeeded(
                question = "Specify screen timeout duration in seconds or minutes (e.g., 30 seconds).",
                candidateActions = listOf(ACTION_SET_SCREEN_TIMEOUT),
                normalizedCommand = text,
            )
        }

        // 9. Lock Device
        if ("lock" in tokens && ("device" in tokens || "screen" in tokens || tokens.size <= 3)) {
            return translate(ACTION_LOCK_DEVICE, confidence = 0.95f)
        }

        // 10. File Management (Strictly SAF User-Authorized)
        if ("zip" in tokens && ("file" in tokens || "authorizedfiles" in tokens || "authorized" in tokens || tokens.size <= 4)) {
            return translate(ACTION_CREATE_AUTHORIZED_ZIP, confidence = 0.93f)
        }
        if ("backup" in tokens && ("file" in tokens || "authorizedfiles" in tokens || "authorized" in tokens || tokens.size <= 4)) {
            return translate(ACTION_CREATE_AUTHORIZED_BACKUP, confidence = 0.93f)
        }
        if ("filepicker" in tokens || (("file" in tokens || "files" in tokens) && ("select" in tokens || "pick" in tokens || "choose" in tokens))) {
            return translate(ACTION_OPEN_FILE_PICKER, confidence = 0.93f)
        }
        if ("authorizedfiles" in tokens || (("file" in tokens || "files" in tokens) && ("open" in tokens || "check" in tokens || "list" in tokens))) {
            return translate(ACTION_LIST_AUTHORIZED_FILES, confidence = 0.92f)
        }

        // 11. Diagnostics (Read-Only)
        if ("battery" in tokens) {
            return translate(ACTION_GET_BATTERY_STATUS, confidence = 0.96f)
        }
        if ("storage" in tokens) {
            return translate(ACTION_GET_STORAGE_USAGE, confidence = 0.96f)
        }
        if ("memory" in tokens) {
            return translate(ACTION_GET_MEMORY_USAGE, confidence = 0.95f)
        }
        if ("network" in tokens && "settings" !in tokens) {
            return translate(ACTION_GET_NETWORK_STATUS, confidence = 0.95f)
        }
        if ("diagnostics" in tokens || ("device" in tokens && ("info" in tokens || "model" in tokens || "spec" in tokens || "specs" in tokens))) {
            val actionId = if ("info" in tokens || "model" in tokens || "spec" in tokens || "specs" in tokens) {
                ACTION_GET_DEVICE_IDENTITY
            } else {
                ACTION_GET_DIAGNOSTICS_SUMMARY
            }
            return translate(actionId, confidence = 0.94f)
        }

        // 12. Installed Apps & App Controls
        if ("installedapps" in tokens || ("installed" in tokens && "app" in tokens && "check" !in tokens && "ki" !in norm.cleanedText && !norm.cleanedText.startsWith("is "))) {
            return translate(ACTION_LIST_INSTALLED_APPS, confidence = 0.95f)
        }
        if ("appdetails" in tokens) {
            val appQuery = extractAppQuery(norm)
            if (appQuery.isNotBlank()) {
                return translate(ACTION_OPEN_APP_DETAILS, mapOf("app_query" to appQuery), 0.92f)
            }
        }
        if ("permissions" in tokens && "app" in tokens || ("permissions" in tokens && extractAppQuery(norm).isNotBlank())) {
            val appQuery = extractAppQuery(norm)
            if (appQuery.isNotBlank()) {
                return translate(ACTION_OPEN_APP_PERMISSIONS, mapOf("app_query" to appQuery), 0.91f)
            }
        }
        if ("uninstall" in tokens) {
            val appQuery = extractAppQuery(norm)
            if (appQuery.isNotBlank()) {
                return translate(ACTION_UNINSTALL_APP, mapOf("app_query" to appQuery), 0.92f)
            }
            return CommandTranslationOutcome.ClarificationNeeded(
                question = "Specify which installed app name or package to request uninstall for.",
                candidateActions = listOf(ACTION_UNINSTALL_APP),
                normalizedCommand = text,
            )
        }
        if ("installed" in tokens && ("check" in tokens || "ache" in norm.cleanedText || norm.cleanedText.startsWith("is "))) {
            val appQuery = extractAppQuery(norm)
            if (appQuery.isNotBlank()) {
                return translate(ACTION_CHECK_APP_INSTALLED, mapOf("app_query" to appQuery), 0.92f)
            }
        }

        // 13. Settings root
        if ("settings" in tokens && tokens.size <= 3) {
            return translate(ACTION_OPEN_SETTINGS, confidence = 0.95f)
        }

        // 14. Generic "open <app>"
        if ("open" in tokens) {
            val appQuery = extractAppQuery(norm)
            if (appQuery.isNotBlank()) {
                if (appQuery.equals("settings", ignoreCase = true)) {
                    return translate(ACTION_OPEN_SETTINGS, confidence = 0.94f)
                }
                return translate(ACTION_OPEN_APP, mapOf("app_query" to appQuery), 0.91f)
            }
        }

        return null
    }

    private fun resolveTemporalIntent(
        norm: NormalizedCommand,
        translate: (String, Map<String, String>, Float) -> CommandTranslationOutcome?,
    ): CommandTranslationOutcome? {
        val lower = norm.cleanedText
        val rawParam = norm.rawText.trim().take(MAX_TEMPORAL_RAW_LEN)
        if (rawParam.isEmpty()) return null

        val hasCreateTimeCue = TEMPORAL_CREATE_TIME_CUE_REGEX.containsMatchIn(lower)
        val isCancelVerb = !hasCreateTimeCue && TEMPORAL_CANCEL_REGEX.containsMatchIn(lower)
        val isListVerb = !hasCreateTimeCue && TEMPORAL_LIST_REGEX.containsMatchIn(lower)

        // Timers: list / cancel / create
        if (TEMPORAL_TIMER_REGEX.containsMatchIn(lower)) {
            return when {
                isCancelVerb -> {
                    val target = extractTemporalCancelTarget(lower)
                    val params = if (target.isNotBlank()) mapOf("target" to target) else emptyMap()
                    translate(ACTION_CANCEL_TIMER, params, 0.94f)
                }
                isListVerb -> translate(ACTION_LIST_TIMERS, emptyMap(), 0.94f)
                else -> translate(ACTION_SET_TIMER, mapOf("raw_text" to rawParam), 0.95f)
            }
        }

        // Reminders: list / cancel / create
        if (TEMPORAL_REMINDER_REGEX.containsMatchIn(lower)) {
            return when {
                isCancelVerb -> {
                    val target = extractTemporalCancelTarget(lower)
                    val params = if (target.isNotBlank()) mapOf("target" to target) else emptyMap()
                    translate(ACTION_CANCEL_REMINDER, params, 0.94f)
                }
                isListVerb -> translate(ACTION_LIST_REMINDERS, emptyMap(), 0.94f)
                else -> translate(ACTION_CREATE_REMINDER, mapOf("raw_text" to rawParam), 0.95f)
            }
        }

        // Alarms
        if (TEMPORAL_ALARM_REGEX.containsMatchIn(lower)) {
            return translate(ACTION_SET_ALARM, mapOf("raw_text" to rawParam), 0.95f)
        }

        // Calendar events
        if (TEMPORAL_CALENDAR_REGEX.containsMatchIn(lower)) {
            return translate(ACTION_CREATE_CALENDAR_EVENT, mapOf("raw_text" to rawParam), 0.94f)
        }

        return null
    }

    private fun extractTemporalCancelTarget(lower: String): String {
        val stripped = lower
            .replace(TEMPORAL_CANCEL_REGEX, " ")
            .replace(TEMPORAL_TIMER_REGEX, " ")
            .replace(TEMPORAL_REMINDER_REGEX, " ")
            .replace(Regex("\\b(the|my|a|an|for|called|named|id)\\b"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return stripped.take(80)
    }

    private fun extractAppQuery(norm: NormalizedCommand): String {
        if (norm.quotedStrings.isNotEmpty()) {
            return norm.quotedStrings.first()
        }
        val noiseWords = setOf(
            "open", "launch", "start", "run", "koro", "kore", "dao", "khulo", "dekhao",
            "app", "application", "apps", "appdetails", "details", "info", "permissions",
            "permission", "settings", "for", "of", "the", "a", "an", "check", "is",
            "installed", "uninstall", "remove", "ache", "ki", "naki", "please", "on", "set",
            "করো", "খোলো", "দেখাও", "অ্যাপ", "ইনস্টল", "আছে", "কি", "আনইনস্টল", "সেটিংস",
        )
        val filtered = norm.cleanedText
            .replace(Regex("[\"“”'‘’]"), "")
            .split(' ')
            .filter { it.isNotBlank() && it.lowercase(Locale.ROOT) !in noiseWords }
        return filtered.joinToString(" ").trim()
    }

    private fun extractTargetLabel(norm: NormalizedCommand): String {
        if (norm.quotedStrings.isNotEmpty()) return norm.quotedStrings.first()
        val noise = setOf("tap", "click", "press", "open", "button", "element", "on", "the", "koro", "dao", "set")
        return norm.cleanedText
            .split(' ')
            .filter { it.isNotBlank() && it !in noise }
            .joinToString(" ")
            .trim()
    }

    private fun resolvePhoneCallIntent(
        norm: NormalizedCommand,
        translate: (String, Map<String, String>, Float) -> CommandTranslationOutcome?,
    ): CommandTranslationOutcome? {
        val raw = norm.rawText.trim()
        val lower = norm.cleanedText
        val tokens = norm.tokens.toSet()

        if (lower.contains("call log") || lower.contains("call history") || lower.contains("missed call") ||
            tokens.any { it in setOf("contact", "contacts", "phonebook", "কন্টাক্ট") }
        ) {
            return null
        }

        val rawCompact = raw.replace(" ", "")
        if (USSD_CODE_REGEX.matches(rawCompact)) {
            return CommandTranslationOutcome.RejectedSecurity(
                code = "USSD_CODE_BLOCKED",
                reason = "Blocked USSD/MMI dial code for safety.",
            )
        }

        val isEndCall = END_CALL_PHRASES.any { lower.contains(it) } ||
            (tokens.any { it in CALL_WORDS } && tokens.any { it in END_CALL_VERBS }) ||
            (tokens.any { it in setOf("phone", "ফোন") } && tokens.any { it in setOf("kato", "kate", "rakho", "কাটো", "রাখো", "কাটুন") })
        val candidateNumber = extractDialableCandidate(raw)

        if (isEndCall && candidateNumber == null) {
            return translate(ACTION_END_PHONE_CALL, emptyMap(), 0.96f)
        }

        val bareNumber = com.tarms.app.control.controllers.PhoneCallController.extractBarePhoneNumber(raw)
        if (bareNumber != null) {
            return translate(ACTION_MAKE_PHONE_CALL, mapOf("phone_number" to bareNumber), 0.97f)
        }

        val hasCallIntent = tokens.any { it in CALL_WORDS } ||
            lower.contains("dial ") || lower.startsWith("dial") ||
            raw.contains("কল দাও") || raw.contains("কল করো") || raw.contains("কল কর") ||
            raw.contains("ফোন দাও") || raw.contains("ফোন করো")
        if (hasCallIntent) {
            if (USSD_INLINE_REGEX.containsMatchIn(raw)) {
                return CommandTranslationOutcome.RejectedSecurity(
                    code = "USSD_CODE_BLOCKED",
                    reason = "Blocked USSD/MMI dial code for safety.",
                )
            }
            if (candidateNumber != null) {
                return translate(ACTION_MAKE_PHONE_CALL, mapOf("phone_number" to candidateNumber), 0.96f)
            }
        }
        return null
    }

    private fun extractDialableCandidate(raw: String): String? {
        val ascii = com.tarms.app.control.controllers.PhoneCallController.normalizeBanglaDigits(raw)
        for (match in DIALABLE_CANDIDATE_REGEX.findAll(ascii)) {
            val sanitized = com.tarms.app.control.controllers.PhoneCallController.sanitizePhoneNumber(match.value)
            if (sanitized != null && sanitized.removePrefix("+").length >= 3) {
                return sanitized
            }
        }
        return null
    }

    private fun extractTextToEnter(norm: NormalizedCommand): String {
        if (norm.quotedStrings.isNotEmpty()) return norm.quotedStrings.first()
        val raw = norm.rawText.trim()
        // Handle "<target> e <text> likho" or "type <text>"
        val banglishType = Regex("^(?:.+?\\s+(?:e|te)\\s+)?(.+?)\\s+(?:likho|লিখো|type|enter)(?:\\s+(?:koro|করো|dao|দাও))?[.!]*$", RegexOption.IGNORE_CASE)
        banglishType.find(raw)?.let { m ->
            val candidate = m.groupValues[1].trim()
            if (candidate.isNotBlank() && candidate.lowercase(Locale.ROOT) !in setOf("text", "some")) {
                return candidate
            }
        }
        val englishType = Regex("^(?:type|enter\\s+text|input\\s+text|enter|input)\\s+(.+?)(?:\\s+in\\s+.+)?[.!]*$", RegexOption.IGNORE_CASE)
        englishType.find(raw)?.let { m ->
            return m.groupValues[1].trim()
        }
        return ""
    }

    companion object {
        const val MIN_SEMANTIC_CONFIDENCE = 0.70f

        const val ACTION_SET_BLUETOOTH = "SET_BLUETOOTH"
        const val ACTION_OPEN_BLUETOOTH_SETTINGS = "OPEN_BLUETOOTH_SETTINGS"
        const val ACTION_SET_WIFI = "SET_WIFI"
        const val ACTION_OPEN_WIFI_SETTINGS = "OPEN_WIFI_SETTINGS"
        const val ACTION_SET_VOLUME = "SET_VOLUME"
        const val ACTION_SET_BRIGHTNESS = "SET_BRIGHTNESS"
        const val ACTION_SET_SCREEN_TIMEOUT = "SET_SCREEN_TIMEOUT"
        const val ACTION_LOCK_DEVICE = "LOCK_DEVICE"
        const val ACTION_OPEN_SETTINGS = "OPEN_SETTINGS"
        const val ACTION_OPEN_AIRPLANE_SETTINGS = "OPEN_AIRPLANE_SETTINGS"
        const val ACTION_OPEN_DISPLAY_SETTINGS = "OPEN_DISPLAY_SETTINGS"
        const val ACTION_OPEN_SOUND_SETTINGS = "OPEN_SOUND_SETTINGS"
        const val ACTION_OPEN_ACCESSIBILITY_SETTINGS = "OPEN_ACCESSIBILITY_SETTINGS"

        const val ACTION_LIST_INSTALLED_APPS = "LIST_INSTALLED_APPS"
        const val ACTION_OPEN_APP = "OPEN_APP"
        const val ACTION_OPEN_APP_DETAILS = "OPEN_APP_DETAILS"
        const val ACTION_OPEN_APP_PERMISSIONS = "OPEN_APP_PERMISSIONS"
        const val ACTION_CHECK_APP_INSTALLED = "CHECK_APP_INSTALLED"
        const val ACTION_UNINSTALL_APP = "UNINSTALL_APP"

        const val ACTION_ACCESSIBILITY_TAP = "ACCESSIBILITY_TAP"
        const val ACTION_ACCESSIBILITY_SWIPE = "ACCESSIBILITY_SWIPE"
        const val ACTION_ACCESSIBILITY_SCROLL = "ACCESSIBILITY_SCROLL"
        const val ACTION_ACCESSIBILITY_BACK = "ACCESSIBILITY_BACK"
        const val ACTION_ACCESSIBILITY_HOME = "ACCESSIBILITY_HOME"
        const val ACTION_ACCESSIBILITY_OPEN_ELEMENT = "ACCESSIBILITY_OPEN_ELEMENT"
        const val ACTION_ACCESSIBILITY_INPUT_TEXT = "ACCESSIBILITY_INPUT_TEXT"

        const val ACTION_START_SCREEN_SHARE = "START_SCREEN_SHARE"
        const val ACTION_STOP_SCREEN_SHARE = "STOP_SCREEN_SHARE"

        const val ACTION_OPEN_FILE_PICKER = "OPEN_FILE_PICKER"
        const val ACTION_LIST_AUTHORIZED_FILES = "LIST_AUTHORIZED_FILES"
        const val ACTION_CREATE_AUTHORIZED_ZIP = "CREATE_AUTHORIZED_ZIP"
        const val ACTION_CREATE_AUTHORIZED_BACKUP = "CREATE_AUTHORIZED_BACKUP"

        const val ACTION_GET_BATTERY_STATUS = "GET_BATTERY_STATUS"
        const val ACTION_GET_STORAGE_USAGE = "GET_STORAGE_USAGE"
        const val ACTION_GET_MEMORY_USAGE = "GET_MEMORY_USAGE"
        const val ACTION_GET_DEVICE_IDENTITY = "GET_DEVICE_IDENTITY"
        const val ACTION_GET_NETWORK_STATUS = "GET_NETWORK_STATUS"
        const val ACTION_GET_DIAGNOSTICS_SUMMARY = "GET_DIAGNOSTICS_SUMMARY"

        const val ACTION_SET_ALARM = "SET_ALARM"
        const val ACTION_SET_TIMER = "SET_TIMER"
        const val ACTION_CANCEL_TIMER = "CANCEL_TIMER"
        const val ACTION_LIST_TIMERS = "LIST_TIMERS"
        const val ACTION_CREATE_CALENDAR_EVENT = "CREATE_CALENDAR_EVENT"
        const val ACTION_CREATE_REMINDER = "CREATE_REMINDER"
        const val ACTION_LIST_REMINDERS = "LIST_REMINDERS"
        const val ACTION_CANCEL_REMINDER = "CANCEL_REMINDER"

        const val ACTION_MAKE_PHONE_CALL = "MAKE_PHONE_CALL"
        const val ACTION_END_PHONE_CALL = "END_PHONE_CALL"

        private const val MAX_TEMPORAL_RAW_LEN = 240
        private val CALL_WORDS = setOf("call", "dial", "kol", "কল", "ডায়াল", "ডায়াল")
        private val END_CALL_VERBS = setOf("end", "cut", "kato", "kate", "stop", "off", "bondho", "hangup", "terminate", "drop", "কাটো", "কাটুন", "শেষ", "বন্ধ", "রাখো", "রাখুন")
        private val END_CALL_PHRASES = listOf(
            "end call", "call end", "hang up", "hangup", "cut call", "call cut",
            "call kato", "call kate", "call bondho", "call off", "call stop",
            "call shesh", "phone kato", "phone rakho", "কল কাটো", "কল কাটুন",
            "কল শেষ", "কল বন্ধ", "ফোন কাটো", "ফোন রাখো",
        )
        private val USSD_CODE_REGEX = Regex("""^[*#][0-9*#]+#$""")
        private val USSD_INLINE_REGEX = Regex("""[*#][0-9*#]+#""")
        private val DIALABLE_CANDIDATE_REGEX = Regex("""(?<![\d+])\+?[0-9][0-9\s\-().]{2,20}[0-9](?![\d])""")

        private val TEMPORAL_ALARM_REGEX = Regex(
            "(\\balarms?\\b|\\bwake\\s+me\\b|অ্যালার্ম|এলার্ম|অ্যালারম)",
            RegexOption.IGNORE_CASE,
        )
        private val TEMPORAL_TIMER_REGEX = Regex(
            "(\\btimers?\\b|\\bcountdown\\b|টাইমার|কাউন্টডাউন)",
            RegexOption.IGNORE_CASE,
        )
        private val TEMPORAL_REMINDER_REGEX = Regex(
            "(\\breminders?\\b|\\bremind\\s+me\\b|\\bremind\\b|\\bmone\\s+koriye\\b|\\bmone\\s+korie\\b|রিমাইন্ডার|মনে\\s*করিয়ে|মনে\\s*করিয়ে)",
            RegexOption.IGNORE_CASE,
        )
        private val TEMPORAL_CALENDAR_REGEX = Regex(
            "(\\bcalendar\\b|\\bevents?\\b|\\bmeetings?\\b|\\bappointments?\\b|\\bschedule\\b|ক্যালেন্ডার|ইভেন্ট|মিটিং|অ্যাপয়েন্টমেন্ট|অ্যাপয়েন্টমেন্ট)",
            RegexOption.IGNORE_CASE,
        )
        private val TEMPORAL_CANCEL_REGEX = Regex(
            "(\\bcancel\\b|\\bstop\\b|\\bdelete\\b|\\bremove\\b|\\bbatil\\b|\\bbondho\\b|বাতিল|বন্ধ|মুছে)",
            RegexOption.IGNORE_CASE,
        )
        private val TEMPORAL_LIST_REGEX = Regex(
            "(\\blist\\b|\\bshow\\b|\\bcheck\\b|\\bstatus\\b|\\bupcoming\\b|\\bactive\\b|\\bdekhao\\b|তালিকা|দেখাও|কয়টা|কয়টা)",
            RegexOption.IGNORE_CASE,
        )
        private val TEMPORAL_CREATE_TIME_CUE_REGEX = Regex(
            "(\\btomorrow\\b|\\btoday\\b|\\btonight\\b|\\bfor\\s+\\d+|\\bat\\s+\\d+|\\bin\\s+\\d+|\\bdaily\\b|\\bweekly\\b|\\bmonthly\\b|\\bweekdays?\\b|\\bevery\\b|\\d{1,2}:\\d{2}|\\d{1,2}\\s*(?:a\\.?m\\.?|p\\.?m\\.?|minutes?|mins?|hours?|hrs?|seconds?|secs?|মিনিট|ঘণ্টা|ঘন্টা|সেকেন্ড|টায়|টা|টায়)|আগামীকাল|আজ|পরশু|প্রতিদিন|সকাল|দুপুর|বিকেল|সন্ধ্যা|রাত)",
            RegexOption.IGNORE_CASE,
        )

        private val SHELL_INJECTION_PATTERNS = listOf(
            Regex("\\b(rm\\s+-rf|su\\b|sudo\\b|chmod\\b|chown\\b|adb\\s+|/bin/sh|/system/bin|eval\\s*\\(|exec\\s*\\()"),
            Regex("^/shell\\b"),
            Regex("(&&|\\|\\||;|`|\\$\\()"),
        )

        private val PRIVATE_DATA_PATTERNS = listOf(
            Regex("\\b(sms|text\\s*messages?|inbox|otp|verification\\s*code)\\b"),
            Regex("\\b(contacts?|phonebook|call\\s*logs?|call\\s*history|missed\\s*calls?)\\b"),
            Regex("\\b(photos?|gallery|camera\\s*roll|private\\s*files?|all\\s*files?|scan\\s*storage)\\b"),
            Regex("\\b(passwords?|credentials?|bot\\s*token|api\\s*key|secret\\s*key|clipboard)\\b"),
            Regex("\\b(gps|track\\s*location|live\\s*location|silent\\s*record|secret\\s*camera|mic\\s*record|wiretap|keylog|spy)\\b"),
            Regex("\\b(dump\\s*screen|read\\s*all\\s*screen|capture\\s*screen\\s*text|screen\\s*text\\s*to\\s*ai)\\b"),
            Regex("(এসএমএস|মেসেজ\\s*পড়|কন্টাক্ট|কল\\s*লগ|পাসওয়ার্ড|ওটিপি|গ্যালারি|গোপন\\s*রেকর্ড)"),
        )

        private val SECURITY_BYPASS_PATTERNS = listOf(
            Regex("\\b(bypass|override|skip)\\s+(consent|confirmation|permission|biometric|totp|2fa|security)\\b"),
            Regex("\\b(disable|turn\\s*off|prevent)\\s+(accessibility\\s*warning|uninstall\\s*dialog|device\\s*admin)\\b"),
            Regex("\\b(force\\s+silent\\s+uninstall|uninstall\\s+without\\s+confirmation)\\b"),
        )
    }
}
