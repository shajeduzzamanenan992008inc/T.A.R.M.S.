package com.tarms.app.command

import com.tarms.app.domain.model.TelegramLanguagePreference
import com.tarms.app.domain.model.TelegramResponseStyle
import com.tarms.app.networking.dto.InlineKeyboardButtonDto
import com.tarms.app.networking.dto.InlineKeyboardMarkupDto
import com.tarms.app.presentation.brand.TARMSBrandSystem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TelegramRenderedMessage(
    val textHtml: String,
    val plainFallback: String,
    val replyMarkup: InlineKeyboardMarkupDto? = null,
    val parseMode: String = "HTML",
    val photoCaptionHtml: String? = null,
)

/**
 * Pure Kotlin Telegram message template & interactive keyboard builder (Phases B05–B12).
 *
 * Every button emits a callback identifier handled directly by [TelegramCommandPoller]
 * and routed through the existing [CommandPipeline] — zero fake or decorative controls.
 */
object TelegramMessageTemplates {

    const val CB_HOME = "ui:home"
    const val CB_AI_CENTER = "ui:ai"
    const val CB_CONTROLS = "ui:controls"
    const val CB_VOICE = "ui:voice"
    const val CB_TASKS = "ui:tasks"
    const val CB_STATUS = "ui:status"
    const val CB_DIAG = "ui:diag"
    const val CB_PERMS = "ui:perms"
    const val CB_HELP = "ui:help"
    const val CB_SETTINGS = "ui:settings"
    const val CB_LANG_MENU = "ui:lang"
    const val CB_STYLE_MENU = "ui:style"
    const val CB_HISTORY = "ui:history"
    const val CB_TASKS_PAGE_PREFIX = "ui:tasks:p:"
    const val CB_DISCONNECT_PROMPT = "ui:disconnect_prompt"
    const val CB_DISCONNECT_CONFIRM = "act:disconnect"

    val VALID_TASK_FILTERS: Set<String> = setOf("ALL", "SUCCESS", "FAILED", "PENDING")

    // Language callbacks
    const val CB_SET_LANG_AUTO = "pref:lang:AUTO"
    const val CB_SET_LANG_EN = "pref:lang:ENGLISH"
    const val CB_SET_LANG_BN = "pref:lang:BANGLA"
    const val CB_SET_LANG_BANGLISH = "pref:lang:BANGLISH"

    // Response style callbacks
    const val CB_SET_STYLE_EXEC = "pref:style:EXECUTIVE"
    const val CB_SET_STYLE_CONCISE = "pref:style:CONCISE"
    const val CB_SET_STYLE_TECH = "pref:style:TECHNICAL"

    // Real command action callbacks (routed through CommandPipeline!)
    const val CB_ACT_WIFI = "act:wifi"
    const val CB_ACT_BT = "act:bt"
    const val CB_ACT_FLASH_ON = "act:flash_on"
    const val CB_ACT_FLASH_OFF = "act:flash_off"
    const val CB_ACT_LOCK = "act:lock"
    const val CB_ACT_CALL_END = "act:call_end"
    const val CB_ACT_BATTERY = "act:battery"
    const val CB_ACT_STORAGE = "act:storage"
    const val CB_ACT_APPS = "act:apps"
    const val CB_ACT_DIAG = "act:diagnostics"
    const val CB_ACT_PERMS = "act:permissions"
    const val CB_ACT_CONN = "act:connection"
    const val CB_ACT_STOP = "act:stop"

    const val TELEGRAM_CAPTION_MAX = 980
    const val TELEGRAM_TEXT_MAX = 3900

    private val PHONE_NUMBER_PREVIEW_REGEX = Regex("""(?<!\d)(\+?\d{2,4})?\d{4,10}(\d{2,4})(?!\d)""")
    private val BOT_TOKEN_PREVIEW_REGEX = Regex("""\b\d{6,14}:[A-Za-z0-9_-]{20,}\b""")
    private val BOT_URL_PATH_REGEX = Regex("""/bot[^/\s]+""")
    private val BEARER_PREVIEW_REGEX = Regex("""(?i)Bearer\s+[A-Za-z0-9._\-]+""")
    private val SECRET_ASSIGN_REGEX = Regex("""(?i)(token|secret|password|apikey|api_key|authorization)\s*[:=]\s*\S+""")
    private val STACK_FRAME_REGEX = Regex("""(?m)^\s*at\s+[\w.$<>()]+\([^)]*\).*$""")
    private val EXCEPTION_PREFIX_REGEX = Regex("""\b(?:java|kotlin|android|okhttp3|retrofit2|javax)\.[A-Za-z0-9_.]+(?:Exception|Error):\s*""")

    /**
     * Masks sensitive arguments (bot tokens, bearer headers, key/secret pairs, phone digits)
     * before displaying command text in Telegram Task Monitor or History summaries.
     */
    fun maskSensitivePreview(raw: String, maxLen: Int = 40): String {
        if (raw.isBlank()) return raw
        val redacted = raw
            .replace(BOT_URL_PATH_REGEX, "/bot[REDACTED]")
            .replace(BOT_TOKEN_PREVIEW_REGEX, "[REDACTED_TOKEN]")
            .replace(BEARER_PREVIEW_REGEX, "Bearer [REDACTED]")
            .replace(SECRET_ASSIGN_REGEX) { "${it.groupValues[1]}=[REDACTED]" }
            .replace(PHONE_NUMBER_PREVIEW_REGEX) { match ->
                val digitsOnly = match.value.filter { it.isDigit() }
                if (digitsOnly.length < 7) {
                    match.value
                } else {
                    val prefix = match.value.take(3)
                    val suffix = match.value.takeLast(2)
                    "$prefix••••$suffix"
                }
            }
            .replace(Regex("""\s+"""), " ")
            .trim()
        return redacted.take(maxLen)
    }

    /**
     * Removes stack traces, Java/Kotlin internal class prefixes, and secret tokens
     * so user-facing Telegram error cards remain clean, safe, and actionable.
     */
    fun sanitizeErrorForUser(raw: String, maxLen: Int = 220): String {
        if (raw.isBlank()) return "Unexpected error occurred."
        val cleaned = raw
            .replace(STACK_FRAME_REGEX, "")
            .replace(Regex("""(?m)^\s*Caused by:.*$"""), "")
            .replace(EXCEPTION_PREFIX_REGEX, "")
            .replace(BOT_URL_PATH_REGEX, "/bot[REDACTED]")
            .replace(BOT_TOKEN_PREVIEW_REGEX, "[REDACTED_TOKEN]")
            .replace(BEARER_PREVIEW_REGEX, "Bearer [REDACTED]")
            .replace(SECRET_ASSIGN_REGEX) { "${it.groupValues[1]}=[REDACTED]" }
            .replace(Regex("""\s+"""), " ")
            .trim()
        return cleaned.ifBlank { "Unexpected error occurred." }.take(maxLen)
    }

    /** Formats real elapsed execution time when available; returns null if unavailable or negative. */
    fun formatDurationMs(durationMs: Long?): String? {
        if (durationMs == null || durationMs < 0L) return null
        return if (durationMs < 1_000L) {
            "$durationMs ms"
        } else {
            val seconds = durationMs / 1_000.0
            String.format(Locale.US, "%.1f s", seconds)
        }
    }

    /** Builds a backward-compatible Task Monitor pagination/filter callback string. */
    fun tasksPageCallback(page: Int, filter: String = "ALL"): String {
        val safeFilter = filter.uppercase(Locale.US).takeIf { it in VALID_TASK_FILTERS } ?: "ALL"
        val safePage = page.coerceAtLeast(0)
        return "$CB_TASKS_PAGE_PREFIX$safePage:$safeFilter"
    }

    /** Parses `ui:tasks:p:<page>:<filter>` safely; returns null for malformed or unknown callbacks. */
    fun parseTasksPageCallback(data: String): Pair<Int, String>? {
        if (!data.startsWith(CB_TASKS_PAGE_PREFIX)) return null
        val payload = data.removePrefix(CB_TASKS_PAGE_PREFIX)
        val parts = payload.split(':')
        if (parts.size != 2) return null
        val page = parts[0].toIntOrNull()?.coerceIn(0, 999) ?: return null
        val filter = parts[1].uppercase(Locale.US)
        if (filter !in VALID_TASK_FILTERS) return null
        return page to filter
    }

    fun escapeHtml(raw: String): String = buildString(raw.length + 16) {
        for (ch in raw) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                else -> append(ch)
            }
        }
    }

    fun stripHtml(html: String): String =
        html.replace(Regex("<[^>]+>"), "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")

    fun welcome(
        connected: Boolean,
        language: TelegramLanguagePreference,
        commandsProcessed: Int,
        pendingReplies: Int,
    ): TelegramRenderedMessage {
        val statusWord = if (connected) {
            when (language) {
                TelegramLanguagePreference.BANGLA -> "সংযুক্ত (ONLINE)"
                TelegramLanguagePreference.BANGLISH -> "CONNECTED (ONLINE)"
                else -> "CONNECTED (ONLINE)"
            }
        } else {
            when (language) {
                TelegramLanguagePreference.BANGLA -> "বিচ্ছিন্ন (OFFLINE)"
                else -> "DISCONNECTED"
            }
        }
        val intro = when (language) {
            TelegramLanguagePreference.BANGLA ->
                "অনুমোদিত টেলিগ্রাম কমান্ডের মাধ্যমে আপনার Android ডিভাইস নিরাপদে পরিচালনার বুদ্ধিমান AI কমান্ড ও অটোমেশন প্ল্যাটফর্ম।"
            TelegramLanguagePreference.BANGLISH ->
                "Authorized Telegram command diye apnar Android device nirapode control korar AI command o automation platform."
            else ->
                "An intelligent personal command and automation assistant for managing supported Android actions through owner-authorized Telegram commands."
        }
        val capabilities = when (language) {
            TelegramLanguagePreference.BANGLA ->
                "▸ <b>AI কমান্ড:</b> বাংলা, Banglish ও English বোঝে\n" +
                    "▸ <b>ভয়েস ও কন্ট্রোল:</b> অ্যাপ ভয়েস + অনুমোদিত কন্ট্রোল\n" +
                    "▸ <b>নিরাপত্তা:</b> মালিকের অনুমতি ও Android পারমিশন গেট"
            TelegramLanguagePreference.BANGLISH ->
                "▸ <b>AI Commands:</b> Bangla, Banglish o English bujhe\n" +
                    "▸ <b>Voice &amp; Control:</b> In-app voice + authorized controls\n" +
                    "▸ <b>Safety:</b> Owner approval &amp; Android permission gate"
            else ->
                "▸ <b>AI Commands:</b> English, বাংলা &amp; Banglish intent\n" +
                    "▸ <b>Voice &amp; Control:</b> Supported controls, calls &amp; tasks\n" +
                    "▸ <b>Safety:</b> Owner-only auth &amp; Android permissions"
        }
        val hint = when (language) {
            TelegramLanguagePreference.BANGLA ->
                "শুরু করুন: <code>Wi-Fi settings kholo</code>, <code>Flashlight on</code>, বা <code>/help</code> লিখুন।"
            TelegramLanguagePreference.BANGLISH ->
                "Shuru korun: <code>Wi-Fi settings kholo</code>, <code>Flashlight on</code>, ba <code>/help</code> likhun."
            else ->
                "Quick start: send <code>Wi-Fi settings open</code>, <code>Flashlight on</code>, or tap a menu button below."
        }
        val sessionLine = when (language) {
            TelegramLanguagePreference.BANGLA -> "◇ <b>সেশন:</b> $commandsProcessed কমান্ড · $pendingReplies অপেক্ষমাণ"
            TelegramLanguagePreference.BANGLISH -> "◇ <b>SESSION:</b> $commandsProcessed command · $pendingReplies queued"
            else -> "◇ <b>SESSION:</b> $commandsProcessed commands · $pendingReplies queued"
        }
        val motionState = if (connected) TelegramBotMotionState.CONNECTED else TelegramBotMotionState.DISCONNECTED
        val motionFrame = TelegramBotAnimationEngine.frameAt(motionState)
        val html = buildString {
            append(TelegramBotAnimationEngine.headerBlock("◈ ${TARMSBrandSystem.BOT_DISPLAY_NAME}", TARMSBrandSystem.TAGLINE))
            append("\n\n${escapeHtml(intro)}\n\n")
            append("$motionFrame <b>STATUS:</b> ${escapeHtml(statusWord)} · 🌐 ${escapeHtml(language.label)}\n")
            append("<code>[${motionState.progressBar}]</code> <i>${motionState.progressStepLabel}</i>\n")
            append("$sessionLine\n\n")
            append("$capabilities\n\n")
            append("$hint\n\n")
            append("<i>⚡ ${escapeHtml(TARMSBrandSystem.FOUNDER_CREDIT)}</i>\n")
            append("<code>${TARMSBrandSystem.Symbols.DIVIDER}</code>")
        }
        val caption = html.take(TELEGRAM_CAPTION_MAX)
        return TelegramRenderedMessage(
            textHtml = html.take(TELEGRAM_TEXT_MAX),
            plainFallback = stripHtml(html).take(TELEGRAM_TEXT_MAX),
            replyMarkup = mainMenuKeyboard(language),
            photoCaptionHtml = caption,
        )
    }

    /** Compact startup sequence card (`BOT_STARTING → CONNECTING → CONNECTED`). */
    fun startupSequenceCard(
        stage: TelegramBotMotionState,
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
        frameIndex: Int = 0,
        reducedMotion: Boolean = false,
    ): TelegramRenderedMessage {
        val sequence = TelegramBotAnimationEngine.startupSequenceStates()
        val lines = sequence.joinToString("\n") { step ->
            val reached = sequence.indexOf(step) <= sequence.indexOf(stage)
            val marker = when {
                step == stage -> TelegramBotAnimationEngine.frameAt(step, frameIndex, reducedMotion)
                reached -> TARMSBrandSystem.Symbols.OK
                else -> "○"
            }
            "$marker ${escapeHtml(step.label(language))}"
        }
        return TelegramBotAnimationEngine.renderStateCard(
            state = stage,
            detail = lines,
            language = language,
            frameIndex = frameIndex,
            reducedMotion = reducedMotion,
            replyMarkup = if (stage == TelegramBotMotionState.CONNECTED) mainMenuKeyboard(language) else null,
        )
    }

    fun mainMenuKeyboard(
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
    ): InlineKeyboardMarkupDto = when (language) {
        TelegramLanguagePreference.BANGLA -> InlineKeyboardMarkupDto(
            inlineKeyboard = listOf(
                listOf(InlineKeyboardButtonDto("◈ AI COMMAND CENTER", callbackData = CB_AI_CENTER)),
                listOf(
                    InlineKeyboardButtonDto("◉ ডিভাইস কন্ট্রোল", callbackData = CB_CONTROLS),
                    InlineKeyboardButtonDto("🎙 ভয়েস AI", callbackData = CB_VOICE),
                ),
                listOf(
                    InlineKeyboardButtonDto("◇ টাস্ক মনিটর", callbackData = CB_TASKS),
                    InlineKeyboardButtonDto("▣ ডায়াগনস্টিকস", callbackData = CB_DIAG),
                ),
                listOf(
                    InlineKeyboardButtonDto("🌐 ভাষা", callbackData = CB_LANG_MENU),
                    InlineKeyboardButtonDto("⚙ সেটিংস", callbackData = CB_SETTINGS),
                ),
                listOf(
                    InlineKeyboardButtonDto("🧾 হিস্ট্রি", callbackData = CB_HISTORY),
                    InlineKeyboardButtonDto("? সাহায্য", callbackData = CB_HELP),
                ),
            ),
        )
        TelegramLanguagePreference.BANGLISH -> InlineKeyboardMarkupDto(
            inlineKeyboard = listOf(
                listOf(InlineKeyboardButtonDto("◈ AI COMMAND CENTER", callbackData = CB_AI_CENTER)),
                listOf(
                    InlineKeyboardButtonDto("◉ DEVICE CONTROL", callbackData = CB_CONTROLS),
                    InlineKeyboardButtonDto("🎙 VOICE AI", callbackData = CB_VOICE),
                ),
                listOf(
                    InlineKeyboardButtonDto("◇ TASK MONITOR", callbackData = CB_TASKS),
                    InlineKeyboardButtonDto("▣ DIAGNOSTICS", callbackData = CB_DIAG),
                ),
                listOf(
                    InlineKeyboardButtonDto("🌐 BHASHA", callbackData = CB_LANG_MENU),
                    InlineKeyboardButtonDto("⚙ SETTINGS", callbackData = CB_SETTINGS),
                ),
                listOf(
                    InlineKeyboardButtonDto("🧾 HISTORY", callbackData = CB_HISTORY),
                    InlineKeyboardButtonDto("? HELP", callbackData = CB_HELP),
                ),
            ),
        )
        else -> InlineKeyboardMarkupDto(
            inlineKeyboard = listOf(
                listOf(
                    InlineKeyboardButtonDto("◈ AI COMMAND CENTER", callbackData = CB_AI_CENTER),
                ),
                listOf(
                    InlineKeyboardButtonDto("◉ ANDROID CONTROL", callbackData = CB_CONTROLS),
                    InlineKeyboardButtonDto("🎙 VOICE INTELLIGENCE", callbackData = CB_VOICE),
                ),
                listOf(
                    InlineKeyboardButtonDto("◇ TASK MONITOR", callbackData = CB_TASKS),
                    InlineKeyboardButtonDto("▣ DIAGNOSTICS", callbackData = CB_DIAG),
                ),
                listOf(
                    InlineKeyboardButtonDto("🌐 LANGUAGE", callbackData = CB_LANG_MENU),
                    InlineKeyboardButtonDto("⚙ PERSONALIZATION", callbackData = CB_SETTINGS),
                ),
                listOf(
                    InlineKeyboardButtonDto("🧾 COMMAND HISTORY", callbackData = CB_HISTORY),
                    InlineKeyboardButtonDto("? HELP & GUIDE", callbackData = CB_HELP),
                ),
            ),
        )
    }

    fun aiCommandCenter(language: TelegramLanguagePreference): TelegramRenderedMessage {
        val body = when (language) {
            TelegramLanguagePreference.BANGLA ->
                "যেকোনো স্বাভাবিক ভাষার কমান্ড লিখুন (বাংলা, Banglish, অথবা English)। AI শুধু কমান্ডটি বুঝে অনুমোদিত Android অ্যাকশনে রূপান্তর করে—ব্যক্তিগত তথ্য কখনো AI-তে পাঠানো হয় না।"
            TelegramLanguagePreference.BANGLISH ->
                "Bangla, Banglish ba English-e command likhun. AI shudhu command bujhe authorized Android action-e translate kore — personal data kokhono AI-e jay na."
            else ->
                "Type any natural-language command in English, Bangla, or Banglish. AI translates intent locally; Android strictly validates and executes every authorized action."
        }
        val html = """
            <b>${TARMSBrandSystem.Symbols.AI} AI Command Center</b>
            
            ${escapeHtml(body)}
            
            <b>Examples</b>
            ${TARMSBrandSystem.Symbols.ARROW} <code>Bluetooth settings kholo</code>
            ${TARMSBrandSystem.Symbols.ARROW} <code>Volume 50% koro</code>
            ${TARMSBrandSystem.Symbols.ARROW} <code>Flashlight on</code> / <code>off</code>
            ${TARMSBrandSystem.Symbols.ARROW} <code>01712345678</code> (direct call / dialer)
            ${TARMSBrandSystem.Symbols.ARROW} <code>call end</code> / <code>কল কাটো</code>
            ${TARMSBrandSystem.Symbols.ARROW} <code>YouTube open koro</code>
            
            <i>${TARMSBrandSystem.Symbols.SHIELD} Owner-only authorization runs before translation.</i>
        """.trimIndent()
        return TelegramRenderedMessage(
            textHtml = html,
            plainFallback = stripHtml(html),
            replyMarkup = InlineKeyboardMarkupDto(
                inlineKeyboard = listOf(
                    listOf(
                        InlineKeyboardButtonDto("Android Controls", callbackData = CB_CONTROLS),
                        InlineKeyboardButtonDto("Command History", callbackData = CB_HISTORY),
                    ),
                    listOf(
                        InlineKeyboardButtonDto("« Main Menu", callbackData = CB_HOME),
                    ),
                ),
            ),
        )
    }

    fun androidControls(
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
    ): TelegramRenderedMessage {
        val title = when (language) {
            TelegramLanguagePreference.BANGLA -> "Android কন্ট্রোল সেন্টার"
            TelegramLanguagePreference.BANGLISH -> "Android Control Center"
            else -> "Android Control Center"
        }
        val desc = when (language) {
            TelegramLanguagePreference.BANGLA ->
                "নিচের প্রতিটি বাটন সরাসরি মূল <code>CommandPipeline</code> এবং Android পারমিশন যাচাইয়ের মাধ্যমে চলে।"
            TelegramLanguagePreference.BANGLISH ->
                "Nicher prottek button shorasori main <code>CommandPipeline</code> o Android permission check diye chole."
            else ->
                "Every button below runs through the existing <code>CommandPipeline</code> and Android permission checks."
        }
        val tips = when (language) {
            TelegramLanguagePreference.BANGLA ->
                "• কল করতে চ্যাটে ৭–১৫ সংখ্যার ফোন নম্বর লিখুন।\n• Android 10+ সেটিংসের জন্য নিরাপদ সিস্টেম প্যানেল খোলা হয়।"
            TelegramLanguagePreference.BANGLISH ->
                "• Call korte chat-e 7–15 digit phone number likhun.\n• Android 10+ settings-er jonno official system panel khola hoy."
            else ->
                "• Phone calling: type any 7–15 digit phone number directly in chat.\n• Hardware actions requiring Android 10+ panels open the official system panel honestly."
        }
        val html = """
            <b>${TARMSBrandSystem.Symbols.CONTROL} $title</b>
            
            $desc
            
            $tips
        """.trimIndent()
        val backLabel = when (language) {
            TelegramLanguagePreference.BANGLA -> "« মূল মেনু"
            else -> "« Main Menu"
        }
        return TelegramRenderedMessage(
            textHtml = html,
            plainFallback = stripHtml(html),
            replyMarkup = InlineKeyboardMarkupDto(
                inlineKeyboard = listOf(
                    listOf(
                        InlineKeyboardButtonDto("📶 Wi-Fi Settings", callbackData = CB_ACT_WIFI),
                        InlineKeyboardButtonDto("🔷 Bluetooth Settings", callbackData = CB_ACT_BT),
                    ),
                    listOf(
                        InlineKeyboardButtonDto("🔦 Flashlight On", callbackData = CB_ACT_FLASH_ON),
                        InlineKeyboardButtonDto("🌑 Flashlight Off", callbackData = CB_ACT_FLASH_OFF),
                    ),
                    listOf(
                        InlineKeyboardButtonDto("🔒 Lock Screen", callbackData = CB_ACT_LOCK),
                        InlineKeyboardButtonDto("📵 End Active Call", callbackData = CB_ACT_CALL_END),
                    ),
                    listOf(
                        InlineKeyboardButtonDto("🔋 Battery", callbackData = CB_ACT_BATTERY),
                        InlineKeyboardButtonDto("💾 Storage", callbackData = CB_ACT_STORAGE),
                    ),
                    listOf(
                        InlineKeyboardButtonDto("📦 Installed Apps", callbackData = CB_ACT_APPS),
                        InlineKeyboardButtonDto("🛑 Emergency Stop", callbackData = CB_ACT_STOP),
                    ),
                    listOf(
                        InlineKeyboardButtonDto(backLabel, callbackData = CB_HOME),
                    ),
                ),
            ),
        )
    }

    fun voiceIntelligenceInfo(language: TelegramLanguagePreference): TelegramRenderedMessage {
        val detail = when (language) {
            TelegramLanguagePreference.BANGLA ->
                "T.A.R.M.S. Android অ্যাপে থাকা <b>Voice Intelligence</b> স্ক্রিনে বাংলা, Banglish ও English স্পিচ-টু-কমান্ড এবং TTS চালু আছে। টেলিগ্রাম ভয়েস নোট ও অডিও মেসেজ এখন রিসিভারের মাধ্যমে গৃহীত হয় — caption দিয়ে সরাসরি কমান্ড পাঠানো যাবে, আর নিরাপদ HTTPS transcription endpoint কনফিগার থাকলে স্বয়ংক্রিয়ভাবে ভয়েস নোট ট্রান্সক্রাইব হয়ে কমান্ড এক্সিকিউট হবে।"
            TelegramLanguagePreference.BANGLISH ->
                "T.A.R.M.S. Android app-er <b>Voice Intelligence</b> screen-e Bangla, Banglish o English speech command ebong TTS active ase. Telegram voice note o audio message ekhon receiver diye receive hoy — caption dile shorasori command chole, ar HTTPS transcription endpoint configured thakle voice transcribe hoye execute hoy."
            else ->
                "The Android app includes full <b>Voice Intelligence</b> (Bangla / Banglish / English SpeechRecognizer + TTS). Incoming Telegram voice notes and audio messages are handled by the owner-gated voice receiver: voice captions execute directly, and voice audio is transcribed via your configured HTTPS Whisper-compatible endpoint (or acknowledged honestly when disabled)."
        }
        val html = """
            <b>${TARMSBrandSystem.Symbols.VOICE} Voice Intelligence</b>
            
            $detail
            
            <b>Supported Voice Pipeline (In-App)</b>
            ${TARMSBrandSystem.Symbols.ARROW} Push-to-talk &amp; continuous mode with instant stop
            ${TARMSBrandSystem.Symbols.ARROW} Shared <code>CommandPipeline</code> &amp; authorization
            ${TARMSBrandSystem.Symbols.ARROW} Truthful spoken result feedback (TTS)
        """.trimIndent()
        return TelegramRenderedMessage(
            textHtml = html,
            plainFallback = stripHtml(html),
            replyMarkup = backToHomeKeyboard(extraRow = listOf(
                InlineKeyboardButtonDto("AI Command Center", callbackData = CB_AI_CENTER),
            )),
        )
    }

    fun voiceMessageReceivedNotice(
        durationSeconds: Int,
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
    ): TelegramRenderedMessage {
        val title = when (language) {
            TelegramLanguagePreference.BANGLA -> "ভয়েস নোট গৃহীত (${durationSeconds}s)"
            TelegramLanguagePreference.BANGLISH -> "Voice Note Received (${durationSeconds}s)"
            else -> "Voice Note Received (${durationSeconds}s)"
        }
        val body = when (language) {
            TelegramLanguagePreference.BANGLA ->
                "এই লোকাল-অনলি বিল্ডে টেলিগ্রাম অডিও ট্রান্সক্রিপশন চালু নেই (কোনো অডিও তৃতীয় পক্ষের সার্ভারে পাঠানো হয় না)।"
            TelegramLanguagePreference.BANGLISH ->
                "Ei local-only build-e Telegram audio transcription not enabled (kono audio third-party server-e jay na)."
            else ->
                "Telegram audio decoding/transcription is not enabled in this local-only build (no audio is uploaded to third-party servers and no background recording is used)."
        }
        val hint = when (language) {
            TelegramLanguagePreference.BANGLA ->
                "দয়া করে কমান্ডটি টেক্সট হিসেবে লিখুন অথবা Android অ্যাপের <b>Voice Intelligence</b> ট্যাব ব্যবহার করুন।"
            TelegramLanguagePreference.BANGLISH ->
                "Doya kore text command likhun ba Android app-er <b>Voice Intelligence</b> tab use korun."
            else ->
                "Please type your command as text, or use the <b>Voice Intelligence</b> tab inside the T.A.R.M.S. Android app."
        }
        val html = """
            <b>${TARMSBrandSystem.Symbols.VOICE} $title</b>
            
            $body
            
            $hint
        """.trimIndent()
        return TelegramRenderedMessage(
            textHtml = html,
            plainFallback = stripHtml(html),
            replyMarkup = backToHomeKeyboard(extraRow = listOf(
                InlineKeyboardButtonDto("Voice Details", callbackData = CB_VOICE),
                InlineKeyboardButtonDto("AI Center", callbackData = CB_AI_CENTER),
            )),
        )
    }

    fun voiceListeningNotice(
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
        frameIndex: Int = 0,
        reducedMotion: Boolean = false,
    ): TelegramRenderedMessage = TelegramBotAnimationEngine.renderStateCard(
        state = TelegramBotMotionState.VOICE_LISTENING,
        language = language,
        frameIndex = frameIndex,
        reducedMotion = reducedMotion,
    )

    fun voiceProcessingNotice(
        durationSeconds: Int,
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
        frameIndex: Int = 0,
        reducedMotion: Boolean = false,
    ): TelegramRenderedMessage {
        val state = TelegramBotMotionState.VOICE_PROCESSING
        val frame = TelegramBotAnimationEngine.frameAt(state, frameIndex, reducedMotion)
        val detail = "${durationSeconds}s"
        val html = buildString {
            append("$frame <b>${escapeHtml(state.label(language))} ($detail)</b>\n")
            append("<code>[${state.progressBar}]</code> <i>${state.progressStepLabel}</i>\n")
            append(escapeHtml(state.description(language)))
        }
        return TelegramRenderedMessage(
            textHtml = html,
            plainFallback = "[VOICE_PROCESSING] ${state.label(language)} ($detail)\n${state.description(language)}",
        )
    }

    fun voiceCommandResult(
        transcript: String,
        durationSeconds: Int,
        record: CommandExecutionRecord,
        style: TelegramResponseStyle,
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
        reducedMotion: Boolean = false,
    ): TelegramRenderedMessage {
        val base = commandResult(record, style, language = language, reducedMotion = reducedMotion)
        val safeTranscript = escapeHtml(transcript)
        val voiceFrame = TelegramBotAnimationEngine.frameAt(TelegramBotMotionState.VOICE_PROCESSING, 0, reducedMotion)
        val header = "<b>$voiceFrame Voice Command (${durationSeconds}s)</b>\n" +
            "<i>Transcript:</i> “$safeTranscript”\n\n"
        val html = header + base.textHtml
        val plain = "Voice Command (${durationSeconds}s)\nTranscript: \"$transcript\"\n\n${base.plainFallback}"
        return base.copy(textHtml = html.take(TELEGRAM_TEXT_MAX), plainFallback = plain.take(TELEGRAM_TEXT_MAX))
    }

    fun voiceCommandErrorNotice(
        reason: String,
        durationSeconds: Int,
        emptySpeech: Boolean = false,
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
        category: SmartErrorCategory = if (emptySpeech) SmartErrorCategory.INVALID_INPUT else TelegramBotAnimationEngine.classifySmartError(message = reason),
    ): TelegramRenderedMessage {
        val title = when (language) {
            TelegramLanguagePreference.BANGLA ->
                if (emptySpeech) "কোনো কথা শনাক্ত হয়নি (${durationSeconds}s)" else "ভয়েস কমান্ড ব্যর্থ হয়েছে (${durationSeconds}s)"
            TelegramLanguagePreference.BANGLISH ->
                if (emptySpeech) "Kono speech shona jayni (${durationSeconds}s)" else "Voice Command Failed (${durationSeconds}s)"
            else ->
                if (emptySpeech) "No Speech Detected (${durationSeconds}s)" else "Voice Command Failed (${durationSeconds}s)"
        }
        val safeReason = sanitizeErrorForUser(reason, maxLen = 200)
        val guidance = category.actionHint(language)
        val retryHint = when (language) {
            TelegramLanguagePreference.BANGLA -> "অনুগ্রহ করে আবার চেষ্টা করুন বা টেক্সট হিসেবে কমান্ড পাঠান।"
            TelegramLanguagePreference.BANGLISH -> "Doya kore abar try korun ba text command pathan."
            else -> "Please try again or send your command as text."
        }
        val html = """
            <b>${TARMSBrandSystem.Symbols.VOICE} $title</b>
            
            ${escapeHtml(safeReason)}
            
            <i>${escapeHtml(guidance)}</i>
            $retryHint
        """.trimIndent()
        val extraRow = if (category == SmartErrorCategory.PERMISSION_REQUIRED) {
            listOf(
                InlineKeyboardButtonDto("⛨ Permissions", callbackData = CB_ACT_PERMS),
                InlineKeyboardButtonDto("Voice Details", callbackData = CB_VOICE),
            )
        } else {
            listOf(
                InlineKeyboardButtonDto("Voice Details", callbackData = CB_VOICE),
            )
        }
        return TelegramRenderedMessage(
            textHtml = html,
            plainFallback = stripHtml(html),
            replyMarkup = backToHomeKeyboard(extraRow = extraRow),
        )
    }

    /**
     * Renders a safe, actionable smart error card for any of the 7 error categories
     * across English, বাংলা, and Banglish — zero stack traces or secret tokens.
     */
    fun smartErrorCard(
        category: SmartErrorCategory,
        reason: String,
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
        reducedMotion: Boolean = false,
    ): TelegramRenderedMessage {
        val safeReason = sanitizeErrorForUser(reason)
        val detail = "${safeReason}\n\n${category.actionHint(language)}"
        val extraButtons = when (category) {
            SmartErrorCategory.PERMISSION_REQUIRED -> listOf(
                InlineKeyboardButtonDto("⛨ Permissions", callbackData = CB_ACT_PERMS),
                InlineKeyboardButtonDto("▣ Diagnostics", callbackData = CB_DIAG),
            )
            SmartErrorCategory.UNSUPPORTED, SmartErrorCategory.INVALID_INPUT -> listOf(
                InlineKeyboardButtonDto("? Help & Guide", callbackData = CB_HELP),
                InlineKeyboardButtonDto("◈ AI Center", callbackData = CB_AI_CENTER),
            )
            SmartErrorCategory.TELEGRAM_API_FAILURE,
            SmartErrorCategory.NETWORK_INTERRUPTION,
            SmartErrorCategory.DELIVERY_PENDING,
            SmartErrorCategory.EXECUTION_FAILURE,
            -> listOf(
                InlineKeyboardButtonDto("▣ Diagnostics", callbackData = CB_DIAG),
                InlineKeyboardButtonDto("◇ Task Monitor", callbackData = CB_TASKS),
            )
        }
        val stateCard = TelegramBotAnimationEngine.renderStateCard(
            state = category.motionState,
            detail = detail,
            language = language,
            reducedMotion = reducedMotion,
            replyMarkup = backToHomeKeyboard(extraRow = extraButtons),
        )
        val titleHeader = "<b>${category.motionState.symbol} ${escapeHtml(category.title(language))}</b>\n"
        return stateCard.copy(
            textHtml = (titleHeader + stateCard.textHtml).take(TELEGRAM_TEXT_MAX),
            plainFallback = ("${category.title(language)}\n${stateCard.plainFallback}").take(TELEGRAM_TEXT_MAX),
        )
    }

    fun taskMonitor(
        records: List<CommandExecutionRecord>,
        pollerStatus: PollerStatus,
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
        deliveryStatusByCommandId: Map<String, String> = emptyMap(),
        retryAttemptsByCommandId: Map<String, Int> = emptyMap(),
        page: Int = 0,
        pageSize: Int = 5,
        statusFilter: String = "ALL",
    ): TelegramRenderedMessage {
        val normalizedFilter = statusFilter.uppercase(Locale.US).takeIf { it in VALID_TASK_FILTERS } ?: "ALL"
        val safePageSize = pageSize.coerceIn(1, 10)
        val filtered = when (normalizedFilter) {
            "SUCCESS" -> records.filter { it.status == CommandStatus.SUCCESS }
            "FAILED" -> records.filter {
                it.status == CommandStatus.FAILED ||
                    it.status == CommandStatus.UNSUPPORTED ||
                    deliveryStatusByCommandId[it.commandId] == "PERMANENT_FAILURE"
            }
            "PENDING" -> records.filter {
                it.status == CommandStatus.WAITING_FOR_PERMISSION ||
                    it.status == CommandStatus.EXECUTING ||
                    it.status == CommandStatus.RECEIVED ||
                    it.status == CommandStatus.VALIDATING ||
                    it.status == CommandStatus.TRANSLATING ||
                    deliveryStatusByCommandId[it.commandId] == "QUEUED_FOR_RETRY"
            }
            else -> records
        }
        val totalPages = if (filtered.isEmpty()) 1 else ((filtered.size - 1) / safePageSize) + 1
        val safePage = page.coerceIn(0, totalPages - 1)
        val slice = filtered.drop(safePage * safePageSize).take(safePageSize)
        val df = SimpleDateFormat("HH:mm:ss", Locale.US)
        val title = when (language) {
            TelegramLanguagePreference.BANGLA -> "লাইভ টাস্ক মনিটর"
            else -> "Live Task Monitor"
        }
        val emptyText = when (language) {
            TelegramLanguagePreference.BANGLA ->
                if (normalizedFilter == "ALL") "<i>এই সেশনে এখনো কোনো কমান্ড রেকর্ড হয়নি।</i>"
                else "<i>এই ফিল্টারে কোনো কমান্ড পাওয়া যায়নি।</i>"
            TelegramLanguagePreference.BANGLISH ->
                if (normalizedFilter == "ALL") "<i>Ei session-e ekhono kono command record hoyni.</i>"
                else "<i>Ei filter-e kono command pawa jayni.</i>"
            else ->
                if (normalizedFilter == "ALL") "<i>No commands recorded in this session yet.</i>\nSend a command or tap a control below."
                else "<i>No commands match the $normalizedFilter filter.</i>"
        }
        val html = buildString {
            append("<b>${TARMSBrandSystem.Symbols.TASKS} $title</b>\n")
            append("Poller: ${if (pollerStatus.isListening) "${TARMSBrandSystem.Symbols.ONLINE} Listening" else "${TARMSBrandSystem.Symbols.OFFLINE} Standby"}")
            append(" · Processed: ${pollerStatus.commandsProcessed} · Queued replies: ${pollerStatus.pendingRepliesCount}\n")
            append("Filter: <code>$normalizedFilter</code> · Page: <code>${safePage + 1}/$totalPages</code> (${filtered.size} total)\n\n")
            if (slice.isEmpty()) {
                append(emptyText)
            } else {
                slice.forEach { rec ->
                    val symbol = TelegramBotAnimationEngine.fromCommandStatus(rec.status).symbol
                    val ts = df.format(Date(rec.timestampEpochMs))
                    val durationPart = formatDurationMs(rec.executionDurationMs)?.let { " · $it" }.orEmpty()
                    val deliveryBadge = deliveryStatusByCommandId[rec.commandId]
                    val retries = retryAttemptsByCommandId[rec.commandId] ?: 0
                    val preview = maskSensitivePreview(rec.sanitizedCommandText, maxLen = 40)
                    append("$symbol <b>${escapeHtml(rec.actionName)}</b> [<code>${rec.status.name}</code>] · $ts$durationPart\n")
                    append("   <code>${escapeHtml(rec.commandId)}</code> — ${escapeHtml(preview)}\n")
                    if (!deliveryBadge.isNullOrBlank() || retries > 0) {
                        val badgeLabel = deliveryBadge ?: "UNKNOWN"
                        val retrySuffix = if (retries > 0) " (retries: $retries)" else ""
                        append("   <i>Reply:</i> <code>${escapeHtml(badgeLabel)}</code>$retrySuffix\n")
                    }
                    if (rec.status == CommandStatus.FAILED || rec.status == CommandStatus.UNSUPPORTED) {
                        val safeErr = sanitizeErrorForUser(rec.resultMessage, maxLen = 80)
                        append("   <i>Reason:</i> ${escapeHtml(safeErr)}\n")
                    }
                }
            }
        }
        fun filterBtn(code: String, label: String) = InlineKeyboardButtonDto(
            text = if (normalizedFilter == code) "✓ $label" else label,
            callbackData = tasksPageCallback(0, code),
        )
        val rows = mutableListOf<List<InlineKeyboardButtonDto>>()
        rows += listOf(
            filterBtn("ALL", "All"),
            filterBtn("SUCCESS", "OK"),
            filterBtn("FAILED", "Failed"),
            filterBtn("PENDING", "Pending"),
        )
        if (totalPages > 1) {
            val navRow = mutableListOf<InlineKeyboardButtonDto>()
            if (safePage > 0) {
                navRow += InlineKeyboardButtonDto("‹ Prev", callbackData = tasksPageCallback(safePage - 1, normalizedFilter))
            }
            if (safePage < totalPages - 1) {
                navRow += InlineKeyboardButtonDto("Next ›", callbackData = tasksPageCallback(safePage + 1, normalizedFilter))
            }
            if (navRow.isNotEmpty()) rows += navRow
        }
        rows += listOf(
            InlineKeyboardButtonDto("Refresh Tasks", callbackData = tasksPageCallback(safePage, normalizedFilter)),
            InlineKeyboardButtonDto("Diagnostics", callbackData = CB_DIAG),
        )
        rows += listOf(
            InlineKeyboardButtonDto("« Main Menu", callbackData = CB_HOME),
        )
        return TelegramRenderedMessage(
            textHtml = html.take(TELEGRAM_TEXT_MAX),
            plainFallback = stripHtml(html).take(TELEGRAM_TEXT_MAX),
            replyMarkup = InlineKeyboardMarkupDto(inlineKeyboard = rows),
        )
    }

    fun systemStatus(
        connected: Boolean,
        pollerStatus: PollerStatus,
        language: TelegramLanguagePreference,
        responseStyle: TelegramResponseStyle,
        motionState: TelegramBotMotionState = if (connected) TelegramBotMotionState.CONNECTED else TelegramBotMotionState.DISCONNECTED,
    ): TelegramRenderedMessage {
        val lastError = pollerStatus.lastPollError?.take(120) ?: "None"
        val lastReplyError = pollerStatus.lastReplyError?.take(140)
        val motionFrame = TelegramBotAnimationEngine.frameAt(motionState)
        val html = buildString {
            append("<b>${TARMSBrandSystem.Symbols.STATUS} System Status</b>\n")
            append("<code>[${motionState.progressBar}]</code> <i>${motionState.progressStepLabel}</i>\n\n")
            append("<b>Telegram:</b> ${if (connected) "${TARMSBrandSystem.Symbols.ONLINE} Connected" else "${TARMSBrandSystem.Symbols.OFFLINE} Disconnected"}\n")
            append("<b>Bot State:</b> $motionFrame ${escapeHtml(motionState.label(language))}\n")
            append("<b>Polling:</b> ${if (pollerStatus.isListening) "Active" else "Stopped"}\n")
            append("<b>Last Update ID:</b> <code>${pollerStatus.lastUpdateId ?: "—"}</code>\n")
            append("<b>Commands Processed:</b> ${pollerStatus.commandsProcessed}\n")
            append("<b>Replies Delivered:</b> ${pollerStatus.repliesDelivered}\n")
            append("<b>Pending Replies:</b> ${pollerStatus.pendingRepliesCount}\n")
            if (pollerStatus.repliesFailed > 0 || pollerStatus.permanentReplyFailures > 0) {
                append("<b>Reply Failures:</b> ${pollerStatus.repliesFailed} (permanent: ${pollerStatus.permanentReplyFailures})\n")
            }
            if (!lastReplyError.isNullOrBlank()) {
                append("<b>Last Reply Error:</b> <code>${escapeHtml(lastReplyError)}</code>\n")
            }
            append("<b>Language:</b> ${escapeHtml(language.label)}\n")
            append("<b>Response Style:</b> ${escapeHtml(responseStyle.label)}\n")
            append("<b>Last Error:</b> <code>${escapeHtml(lastError)}</code>\n\n")
            append("<i>${escapeHtml(TARMSBrandSystem.FOUNDER_CREDIT)}</i>")
        }
        return TelegramRenderedMessage(
            textHtml = html,
            plainFallback = stripHtml(html),
            replyMarkup = InlineKeyboardMarkupDto(
                inlineKeyboard = listOf(
                    listOf(
                        InlineKeyboardButtonDto("Refresh", callbackData = CB_STATUS),
                        InlineKeyboardButtonDto("Permissions", callbackData = CB_ACT_PERMS),
                    ),
                    listOf(
                        InlineKeyboardButtonDto("Run Diagnostics", callbackData = CB_ACT_DIAG),
                        InlineKeyboardButtonDto("Task Monitor", callbackData = CB_TASKS),
                    ),
                    listOf(
                        InlineKeyboardButtonDto("« Main Menu", callbackData = CB_HOME),
                    ),
                ),
            ),
        )
    }

    fun languageMenu(current: TelegramLanguagePreference): TelegramRenderedMessage {
        fun label(pref: TelegramLanguagePreference, text: String) =
            if (current == pref) "✓ $text" else text
        val title = when (current) {
            TelegramLanguagePreference.BANGLA -> "ভাষা নির্বাচন"
            TelegramLanguagePreference.BANGLISH -> "Language Preferences"
            else -> "Language Preferences"
        }
        val body = when (current) {
            TelegramLanguagePreference.BANGLA ->
                "মেনু ও স্ট্যাটাস রিপ্লাইয়ের জন্য পছন্দের ভাষা বেছে নিন। কমান্ড সবসময় বাংলা, Banglish ও English বোঝে।"
            TelegramLanguagePreference.BANGLISH ->
                "Menu o status reply-er jonno pochonder bhasha select korun. Command shobshomoy Bangla, Banglish o English bujhe."
            else ->
                "Choose the preferred reply language for T.A.R.M.S. Telegram menus and status cards. Command understanding always supports Bangla, Banglish, and English."
        }
        val html = """
            <b>$title</b>
            
            Current: <b>${escapeHtml(current.label)}</b>
            
            $body
        """.trimIndent()
        return TelegramRenderedMessage(
            textHtml = html,
            plainFallback = stripHtml(html),
            replyMarkup = InlineKeyboardMarkupDto(
                inlineKeyboard = listOf(
                    listOf(
                        InlineKeyboardButtonDto(label(TelegramLanguagePreference.AUTO, "Auto"), callbackData = CB_SET_LANG_AUTO),
                        InlineKeyboardButtonDto(label(TelegramLanguagePreference.ENGLISH, "English"), callbackData = CB_SET_LANG_EN),
                    ),
                    listOf(
                        InlineKeyboardButtonDto(label(TelegramLanguagePreference.BANGLA, "বাংলা"), callbackData = CB_SET_LANG_BN),
                        InlineKeyboardButtonDto(label(TelegramLanguagePreference.BANGLISH, "Banglish"), callbackData = CB_SET_LANG_BANGLISH),
                    ),
                    listOf(
                        InlineKeyboardButtonDto("« Main Menu", callbackData = CB_HOME),
                    ),
                ),
            ),
        )
    }

    fun responseStyleMenu(
        current: TelegramResponseStyle,
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
    ): TelegramRenderedMessage {
        fun label(pref: TelegramResponseStyle, text: String) =
            if (current == pref) "✓ $text" else text
        val title = when (language) {
            TelegramLanguagePreference.BANGLA -> "রেসপন্স স্টাইল"
            else -> "Response Style"
        }
        val body = when (language) {
            TelegramLanguagePreference.BANGLA ->
                "• <b>Executive</b>: পরিষ্কার ব্র্যান্ডেড হেডার + ফলাফল + তথ্য\n• <b>Concise</b>: সংক্ষিপ্ত এক লাইনের স্ট্যাটাস\n• <b>Technical</b>: কমান্ড ID, অ্যাকশন কোড ও ইঞ্জিন তথ্যসহ"
            TelegramLanguagePreference.BANGLISH ->
                "• <b>Executive</b>: clean branded header + outcome + context\n• <b>Concise</b>: short ek-line status\n• <b>Technical</b>: command ID, action code o engine shoho"
            else ->
                "• <b>Executive</b>: clean branded header + outcome + context\n• <b>Concise</b>: short single-line status result\n• <b>Technical</b>: includes command ID, action code, and translation engine"
        }
        val html = """
            <b>$title</b>
            
            Current: <b>${escapeHtml(current.label)}</b>
            
            $body
        """.trimIndent()
        return TelegramRenderedMessage(
            textHtml = html,
            plainFallback = stripHtml(html),
            replyMarkup = InlineKeyboardMarkupDto(
                inlineKeyboard = listOf(
                    listOf(
                        InlineKeyboardButtonDto(label(TelegramResponseStyle.EXECUTIVE, "Executive"), callbackData = CB_SET_STYLE_EXEC),
                        InlineKeyboardButtonDto(label(TelegramResponseStyle.CONCISE, "Concise"), callbackData = CB_SET_STYLE_CONCISE),
                        InlineKeyboardButtonDto(label(TelegramResponseStyle.TECHNICAL, "Technical"), callbackData = CB_SET_STYLE_TECH),
                    ),
                    listOf(
                        InlineKeyboardButtonDto("« Settings", callbackData = CB_SETTINGS),
                    ),
                ),
            ),
        )
    }

    fun settingsMenu(
        language: TelegramLanguagePreference,
        responseStyle: TelegramResponseStyle,
    ): TelegramRenderedMessage {
        val title = when (language) {
            TelegramLanguagePreference.BANGLA -> "সেটিংস ও পার্সোনালাইজেশন"
            else -> "Settings &amp; Personalization"
        }
        val html = """
            <b>$title</b>
            
            <b>Language:</b> ${escapeHtml(language.label)}
            <b>Response Style:</b> ${escapeHtml(responseStyle.label)}
            <b>Connection:</b> Owner Chat ID + Bot Token (Android Keystore)
            <b>Visual Theme:</b> In-app Midnight Dark / Daylight Crisp / System &amp; Reduced Motion controls
        """.trimIndent()
        return TelegramRenderedMessage(
            textHtml = html,
            plainFallback = stripHtml(html),
            replyMarkup = InlineKeyboardMarkupDto(
                inlineKeyboard = listOf(
                    listOf(
                        InlineKeyboardButtonDto("Language", callbackData = CB_LANG_MENU),
                        InlineKeyboardButtonDto("Response Style", callbackData = CB_STYLE_MENU),
                    ),
                    listOf(
                        InlineKeyboardButtonDto("Permissions", callbackData = CB_ACT_PERMS),
                        InlineKeyboardButtonDto("Disconnect Bot", callbackData = CB_DISCONNECT_PROMPT),
                    ),
                    listOf(
                        InlineKeyboardButtonDto("« Main Menu", callbackData = CB_HOME),
                    ),
                ),
            ),
        )
    }

    fun disconnectConfirmation(
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
    ): TelegramRenderedMessage {
        val title = when (language) {
            TelegramLanguagePreference.BANGLA -> "সংযোগ বিচ্ছিন্ন নিশ্চিত করুন"
            else -> "Confirm Disconnect"
        }
        val body = when (language) {
            TelegramLanguagePreference.BANGLA ->
                "বিচ্ছিন্ন করলে টেলিগ্রাম সেশন স্টেট পরিষ্কার হবে এবং Android অ্যাপ থেকে পুনরায় সংযুক্ত না করা পর্যন্ত পোলিং বন্ধ থাকবে।"
            TelegramLanguagePreference.BANGLISH ->
                "Disconnect korle Telegram session state clear hobe ebong Android app theke abar connect na kora porjonto polling bondho thakbe."
            else ->
                "Disconnecting clears the active Telegram session state and stops command polling until reconnected from the Android app."
        }
        val html = """
            <b>${TARMSBrandSystem.Symbols.WARN} $title</b>
            
            $body
        """.trimIndent()
        return TelegramRenderedMessage(
            textHtml = html,
            plainFallback = stripHtml(html),
            replyMarkup = InlineKeyboardMarkupDto(
                inlineKeyboard = listOf(
                    listOf(
                        InlineKeyboardButtonDto("Yes, Disconnect", callbackData = CB_DISCONNECT_CONFIRM),
                        InlineKeyboardButtonDto("Cancel", callbackData = CB_SETTINGS),
                    ),
                ),
            ),
        )
    }

    fun helpGuide(
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
    ): TelegramRenderedMessage {
        val title = when (language) {
            TelegramLanguagePreference.BANGLA -> "${TARMSBrandSystem.OFFICIAL_NAME} কমান্ড গাইড"
            else -> "${TARMSBrandSystem.OFFICIAL_NAME} Command Guide"
        }
        val privacyNote = when (language) {
            TelegramLanguagePreference.BANGLA ->
                "গোপনীয়তার জন্য কল লগ, SMS ইনবক্স এবং পূর্ণ কন্টাক্ট এক্সপোর্ট ব্লক রাখা হয়েছে।"
            TelegramLanguagePreference.BANGLISH ->
                "Privacy-er jonno call logs, SMS inbox ar full contact export blocked rakha hoyese."
            else ->
                "Call logs, SMS inbox, and full contact export remain blocked for privacy."
        }
        val html = """
            <b>${TARMSBrandSystem.Symbols.HELP} $title</b>
            
            <b>Navigation Commands</b>
            <code>/start</code> — Welcome card &amp; interactive menu
            <code>/menu</code> — Command Center buttons
            <code>/controls</code> — Hardware &amp; system actions
            <code>/tasks</code> — Live task monitor
            <code>/status</code> — Poller &amp; connection health
            <code>/voice</code> — Voice Intelligence info
            <code>/lang</code> — Language settings
            <code>/settings</code> — Personalization &amp; disconnect
            <code>/help</code> — This command guide
            
            <b>Natural-Language Examples</b>
            ${TARMSBrandSystem.Symbols.ARROW} <code>Bluetooth on</code> / <code>Wi-Fi settings kholo</code>
            ${TARMSBrandSystem.Symbols.ARROW} <code>Volume 50%</code> / <code>Brightness 80%</code>
            ${TARMSBrandSystem.Symbols.ARROW} <code>Flashlight on</code> / <code>off</code>
            ${TARMSBrandSystem.Symbols.ARROW} <code>01712345678</code> / <code>call +8801712345678</code>
            ${TARMSBrandSystem.Symbols.ARROW} <code>call end</code> / <code>কল কাটো</code>
            ${TARMSBrandSystem.Symbols.ARROW} <code>Phone lock</code> / <code>Battery check</code> / <code>Storage check</code>
            
            <i>${TARMSBrandSystem.Symbols.SHIELD} $privacyNote</i>
        """.trimIndent()
        return TelegramRenderedMessage(
            textHtml = html,
            plainFallback = stripHtml(html),
            replyMarkup = backToHomeKeyboard(),
        )
    }

    fun commandProgress(
        stage: CommandStatus,
        sanitizedInput: String,
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
        frameIndex: Int = 0,
        reducedMotion: Boolean = false,
        contextHint: String? = null,
    ): TelegramRenderedMessage {
        val motionState = TelegramBotAnimationEngine.fromCommandStatus(stage)
        val frame = TelegramBotAnimationEngine.frameAt(motionState, frameIndex, reducedMotion)
        val label = when (stage) {
            CommandStatus.RECEIVED -> when (language) {
                TelegramLanguagePreference.BANGLA -> "কমান্ড গৃহীত হয়েছে"
                TelegramLanguagePreference.BANGLISH -> "Command received"
                else -> "Command received"
            }
            CommandStatus.VALIDATING -> when (language) {
                TelegramLanguagePreference.BANGLA -> "অনুমতি যাচাই হচ্ছে"
                TelegramLanguagePreference.BANGLISH -> "Authorization check hochhe"
                else -> "Processing command"
            }
            CommandStatus.TRANSLATING -> when (language) {
                TelegramLanguagePreference.BANGLA -> "AI কমান্ড বিশ্লেষণ করছে"
                TelegramLanguagePreference.BANGLISH -> "AI intent analyze korche"
                else -> "AI analyzing intent"
            }
            CommandStatus.EXECUTING -> when (language) {
                TelegramLanguagePreference.BANGLA -> "অ্যাকশন কার্যকর হচ্ছে"
                TelegramLanguagePreference.BANGLISH -> "Executing authorized action"
                else -> "Executing authorized action"
            }
            else -> motionState.label(language)
        }
        val safeSnippet = maskSensitivePreview(sanitizedInput, maxLen = 120)
        val safeHint = contextHint?.takeIf { it.isNotBlank() }?.let { sanitizeErrorForUser(it, maxLen = 120) }
        val html = buildString {
            append("$frame <b>${escapeHtml(label)}</b>\n")
            append("<code>[${motionState.progressBar}]</code> <i>${motionState.progressStepLabel}</i>\n")
            if (safeHint != null) {
                append("<i>${escapeHtml(safeHint)}</i>\n")
            }
            append("<code>${escapeHtml(safeSnippet)}</code>")
        }.take(TELEGRAM_TEXT_MAX)
        val plain = buildString {
            append("[$stage] $label [${motionState.progressBar}] ${motionState.progressStepLabel}")
            if (safeHint != null) append(" — $safeHint")
            append(": $safeSnippet")
        }.take(TELEGRAM_TEXT_MAX)
        return TelegramRenderedMessage(
            textHtml = html,
            plainFallback = plain,
        )
    }

    fun commandResult(
        record: CommandExecutionRecord,
        style: TelegramResponseStyle,
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
        reducedMotion: Boolean = false,
    ): TelegramRenderedMessage {
        val motionState = TelegramBotAnimationEngine.fromCommandStatus(record.status)
        val frame = TelegramBotAnimationEngine.frameAt(motionState, frameIndex = 0, reducedMotion = reducedMotion)
        val codeSuffix = record.outcomeCode?.takeIf { it.isNotBlank() && it != record.status.name }
            ?.let { " / $it" }
            .orEmpty()
        val symbol = when (record.status) {
            CommandStatus.SUCCESS -> TARMSBrandSystem.Symbols.OK
            CommandStatus.WAITING_FOR_PERMISSION -> TARMSBrandSystem.Symbols.WARN
            CommandStatus.FAILED, CommandStatus.UNSUPPORTED, CommandStatus.CANCELLED -> TARMSBrandSystem.Symbols.FAIL
            else -> frame
        }
        val heading = when (record.status) {
            CommandStatus.SUCCESS -> "SUCCESS"
            CommandStatus.WAITING_FOR_PERMISSION -> "WAITING FOR PERMISSION"
            CommandStatus.FAILED -> "FAILED"
            CommandStatus.UNSUPPORTED -> "UNSUPPORTED COMMAND"
            CommandStatus.CANCELLED -> "CANCELLED"
            CommandStatus.RECEIVED -> "COMMAND RECEIVED"
            CommandStatus.VALIDATING -> "VALIDATING"
            CommandStatus.TRANSLATING -> "PROCESSING"
            CommandStatus.EXECUTING -> "EXECUTING"
        }
        val statusSummary = when (record.status) {
            CommandStatus.SUCCESS -> "Completed"
            CommandStatus.WAITING_FOR_PERMISSION -> "Permission required"
            CommandStatus.FAILED -> "Failed"
            CommandStatus.UNSUPPORTED -> "Unsupported"
            CommandStatus.CANCELLED -> "Cancelled"
            CommandStatus.RECEIVED -> "Received"
            CommandStatus.VALIDATING -> "Validating"
            CommandStatus.TRANSLATING -> "Processing"
            CommandStatus.EXECUTING -> "Executing"
        }
        val readableAction = record.actionName
            .lowercase(Locale.US)
            .split('_')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercaseChar() } }
            .ifBlank { record.actionName }
        val safeResultMsg = sanitizeErrorForUser(record.resultMessage, maxLen = 600)
        val durationText = formatDurationMs(record.executionDurationMs)
        val isErrorOutcome = record.status == CommandStatus.FAILED ||
            record.status == CommandStatus.UNSUPPORTED ||
            record.status == CommandStatus.WAITING_FOR_PERMISSION
        val smartGuidance = if (isErrorOutcome) {
            TelegramBotAnimationEngine.classifySmartError(
                status = record.status,
                outcomeCode = record.outcomeCode,
                message = record.resultMessage,
            ).actionHint(language)
        } else {
            null
        }
        val plain = buildString {
            append("$symbol $heading [${motionState.progressBar}]\n")
            append("$safeResultMsg\n\n")
            append("Action: $readableAction (${record.actionName})\n")
            append("Status: $statusSummary")
            if (codeSuffix.isNotBlank()) append(" [$codeSuffix]".replace("[ / ", "["))
            if (durationText != null) append("\nDuration: $durationText")
            if (smartGuidance != null) append("\nNext step: $smartGuidance")
        }
        val html = when (style) {
            TelegramResponseStyle.CONCISE ->
                "$symbol <b>$heading</b> · <b>${escapeHtml(record.actionName)}</b> — ${escapeHtml(safeResultMsg)}" +
                    (durationText?.let { " (<code>$it</code>)" }.orEmpty())
            TelegramResponseStyle.TECHNICAL -> buildString {
                append("$symbol <b>[${record.status.name}${escapeHtml(codeSuffix)}]</b> <code>${escapeHtml(record.actionName)}</code>\n")
                append("<code>[${motionState.progressBar}]</code> <i>${motionState.progressStepLabel}</i>\n")
                append("${escapeHtml(safeResultMsg)}\n")
                append("\n<i>ID:</i> <code>${escapeHtml(record.commandId)}</code>")
                if (durationText != null) append(" · <i>Duration:</i> <code>$durationText</code>")
                record.languageTag?.let { append(" · <i>Lang:</i> <code>${escapeHtml(it)}</code>") }
                record.translationSource?.let { append(" · <i>Engine:</i> <code>${escapeHtml(it)}</code>") }
                if (smartGuidance != null) append("\n<i>Next:</i> ${escapeHtml(smartGuidance)}")
            }
            TelegramResponseStyle.EXECUTIVE -> buildString {
                append("$symbol <b>$heading</b>\n")
                append("<code>[${motionState.progressBar}]</code> <i>${motionState.progressStepLabel}</i>\n\n")
                append("${escapeHtml(safeResultMsg)}\n\n")
                append("<b>Action:</b> ${escapeHtml(readableAction)} (<code>${escapeHtml(record.actionName)}</code>)\n")
                append("<b>Status:</b> ${escapeHtml(statusSummary)}")
                if (codeSuffix.isNotBlank()) append(" · <code>${escapeHtml(record.outcomeCode.orEmpty())}</code>")
                if (durationText != null) append("\n<b>Duration:</b> <code>$durationText</code>")
                if (smartGuidance != null) append("\n\n<i>${escapeHtml(smartGuidance)}</i>")
            }
        }
        val actionRows = mutableListOf<List<InlineKeyboardButtonDto>>()
        when (record.status) {
            CommandStatus.WAITING_FOR_PERMISSION -> actionRows += listOf(
                InlineKeyboardButtonDto("⛨ Permissions", callbackData = CB_ACT_PERMS),
                InlineKeyboardButtonDto("▣ Diagnostics", callbackData = CB_ACT_DIAG),
            )
            CommandStatus.FAILED -> actionRows += listOf(
                InlineKeyboardButtonDto("▣ Diagnostics", callbackData = CB_DIAG),
                InlineKeyboardButtonDto("? Help", callbackData = CB_HELP),
            )
            CommandStatus.UNSUPPORTED -> actionRows += listOf(
                InlineKeyboardButtonDto("? Help & Guide", callbackData = CB_HELP),
                InlineKeyboardButtonDto("◈ AI Center", callbackData = CB_AI_CENTER),
            )
            else -> Unit
        }
        actionRows += listOf(
            InlineKeyboardButtonDto("Task Monitor", callbackData = CB_TASKS),
            InlineKeyboardButtonDto("« Menu", callbackData = CB_HOME),
        )
        return TelegramRenderedMessage(
            textHtml = html.take(TELEGRAM_TEXT_MAX),
            plainFallback = plain.take(TELEGRAM_TEXT_MAX),
            replyMarkup = InlineKeyboardMarkupDto(inlineKeyboard = actionRows),
        )
    }

    fun automationStatusCard(
        progress: AutomationExecutionProgress,
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
        frameIndex: Int = 0,
        reducedMotion: Boolean = false,
    ): TelegramRenderedMessage {
        val state = TelegramBotAnimationEngine.fromAutomationRunState(progress.state)
        val stepBar = TelegramBotAnimationEngine.realStepProgressBar(
            completedSteps = progress.currentStepIndex,
            totalSteps = progress.totalSteps,
        )
        val workflowTitle = progress.workflowName ?: progress.workflowId ?: "Automation Workflow"
        val detail = buildString {
            append("$workflowTitle (${progress.currentStepIndex}/${progress.totalSteps} steps)")
            progress.lastError?.takeIf { it.isNotBlank() }?.let { append("\nReason: ${it.take(240)}") }
        }
        return TelegramBotAnimationEngine.renderStateCard(
            state = state,
            detail = detail,
            language = language,
            frameIndex = frameIndex,
            reducedMotion = reducedMotion,
            progressOverride = stepBar,
            replyMarkup = backToHomeKeyboard(
                extraRow = listOf(InlineKeyboardButtonDto("Task Monitor", callbackData = CB_TASKS)),
            ),
        )
    }

    fun deliveryStatusCard(
        state: TelegramBotMotionState,
        commandId: String,
        detail: String,
        attempt: Int,
        maxAttempts: Int,
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
        reducedMotion: Boolean = false,
    ): TelegramRenderedMessage = TelegramBotAnimationEngine.renderStateCard(
        state = state,
        detail = "Command: $commandId\nAttempt: $attempt/$maxAttempts\n$detail",
        language = language,
        reducedMotion = reducedMotion,
        replyMarkup = backToHomeKeyboard(
            extraRow = listOf(InlineKeyboardButtonDto("Diagnostics", callbackData = CB_STATUS)),
        ),
    )

    fun securityAlertCard(
        reason: String,
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
        reducedMotion: Boolean = false,
    ): TelegramRenderedMessage = TelegramBotAnimationEngine.renderStateCard(
        state = TelegramBotMotionState.SECURITY_ALERT,
        detail = reason,
        language = language,
        reducedMotion = reducedMotion,
        replyMarkup = backToHomeKeyboard(
            extraRow = listOf(InlineKeyboardButtonDto("System Status", callbackData = CB_STATUS)),
        ),
    )

    fun botLifecycleCard(
        state: TelegramBotMotionState,
        detail: String? = null,
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
        frameIndex: Int = 0,
        reducedMotion: Boolean = false,
    ): TelegramRenderedMessage = TelegramBotAnimationEngine.renderStateCard(
        state = state,
        detail = detail,
        language = language,
        frameIndex = frameIndex,
        reducedMotion = reducedMotion,
        replyMarkup = if (state == TelegramBotMotionState.CONNECTED || state == TelegramBotMotionState.IDLE) {
            mainMenuKeyboard()
        } else {
            backToHomeKeyboard()
        },
    )

    private fun backToHomeKeyboard(
        extraRow: List<InlineKeyboardButtonDto> = emptyList(),
    ): InlineKeyboardMarkupDto {
        val rows = mutableListOf<List<InlineKeyboardButtonDto>>()
        if (extraRow.isNotEmpty()) rows += extraRow
        rows += listOf(InlineKeyboardButtonDto("« Main Menu", callbackData = CB_HOME))
        return InlineKeyboardMarkupDto(inlineKeyboard = rows)
    }
}
