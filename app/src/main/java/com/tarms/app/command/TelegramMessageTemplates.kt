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
    const val CB_DISCONNECT_PROMPT = "ui:disconnect_prompt"
    const val CB_DISCONNECT_CONFIRM = "act:disconnect"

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
                TelegramLanguagePreference.BANGLA -> "সংযুক্ত (Online)"
                TelegramLanguagePreference.BANGLISH -> "Connected (Online)"
                else -> "Connected (Online)"
            }
        } else {
            "Disconnected"
        }
        val intro = when (language) {
            TelegramLanguagePreference.BANGLA ->
                "অনুমোদিত টেলিগ্রাম কমান্ডের মাধ্যমে আপনার Android ডিভাইস নিরাপদে নিয়ন্ত্রণের AI-চালিত কমান্ড প্ল্যাটফর্ম।"
            TelegramLanguagePreference.BANGLISH ->
                "Authorized Telegram command diye apnar Android phone control korar AI-powered command platform."
            else ->
                "A futuristic AI-powered command interface for managing supported Android actions through authorized Telegram commands."
        }
        val hint = when (language) {
            TelegramLanguagePreference.BANGLA ->
                "সরাসরি লিখুন: <code>Wi-Fi settings kholo</code>, <code>Flashlight on</code>, <code>01712345678</code>, বা <code>কল কাটো</code>।"
            TelegramLanguagePreference.BANGLISH ->
                "Direct likhun: <code>Wi-Fi settings kholo</code>, <code>Flashlight on</code>, <code>01712345678</code>, ba <code>call kato</code>."
            else ->
                "Send any natural command: <code>Wi-Fi settings open</code>, <code>Flashlight on</code>, a phone number to call, or <code>call end</code>."
        }
        val html = buildString {
            append("<code>${TARMSBrandSystem.Symbols.DIVIDER}</code>\n")
            append("<b>${TARMSBrandSystem.Symbols.AI} ${TARMSBrandSystem.OFFICIAL_NAME}</b>\n")
            append("<i>${escapeHtml(TARMSBrandSystem.TAGLINE)}</i>\n")
            append("<code>${TARMSBrandSystem.Symbols.DIVIDER}</code>\n\n")
            append("${escapeHtml(intro)}\n\n")
            append("${if (connected) TARMSBrandSystem.Symbols.ONLINE else TARMSBrandSystem.Symbols.OFFLINE} <b>SYSTEM STATUS:</b> ${escapeHtml(statusWord.uppercase())}\n")
            append("${TARMSBrandSystem.Symbols.NODE} <b>LANGUAGE:</b> ${escapeHtml(language.label)}\n")
            append("${TARMSBrandSystem.Symbols.NODE} <b>SESSION:</b> $commandsProcessed commands · $pendingReplies queued\n")
            append("${TARMSBrandSystem.Symbols.NODE} <b>ENGINE:</b> AI Commands · Phone Call / End · Controls · Task Monitor\n\n")
            append("$hint\n\n")
            append("<i>${escapeHtml(TARMSBrandSystem.FOUNDER_CREDIT)}</i>\n")
            append("<code>${TARMSBrandSystem.Symbols.DIVIDER}</code>")
        }
        val caption = html.take(TELEGRAM_CAPTION_MAX)
        return TelegramRenderedMessage(
            textHtml = html.take(TELEGRAM_TEXT_MAX),
            plainFallback = stripHtml(html).take(TELEGRAM_TEXT_MAX),
            replyMarkup = mainMenuKeyboard(),
            photoCaptionHtml = caption,
        )
    }

    fun mainMenuKeyboard(): InlineKeyboardMarkupDto = InlineKeyboardMarkupDto(
        inlineKeyboard = listOf(
            listOf(
                InlineKeyboardButtonDto("${TARMSBrandSystem.Symbols.AI} AI COMMAND CENTER", callbackData = CB_AI_CENTER),
            ),
            listOf(
                InlineKeyboardButtonDto("${TARMSBrandSystem.Symbols.CONTROL} ANDROID CONTROL", callbackData = CB_CONTROLS),
                InlineKeyboardButtonDto("${TARMSBrandSystem.Symbols.VOICE} VOICE INTELLIGENCE", callbackData = CB_VOICE),
            ),
            listOf(
                InlineKeyboardButtonDto("${TARMSBrandSystem.Symbols.TASKS} TASK MONITOR", callbackData = CB_TASKS),
                InlineKeyboardButtonDto("${TARMSBrandSystem.Symbols.STATUS} DIAGNOSTICS", callbackData = CB_DIAG),
            ),
            listOf(
                InlineKeyboardButtonDto("${TARMSBrandSystem.Symbols.NODE} LANGUAGE", callbackData = CB_LANG_MENU),
                InlineKeyboardButtonDto("${TARMSBrandSystem.Symbols.SETTINGS} PERSONALIZATION", callbackData = CB_SETTINGS),
            ),
            listOf(
                InlineKeyboardButtonDto("${TARMSBrandSystem.Symbols.HELP} HELP & COMMANDS", callbackData = CB_HELP),
            ),
        ),
    )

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

    fun androidControls(): TelegramRenderedMessage {
        val html = """
            <b>${TARMSBrandSystem.Symbols.CONTROL} Android Control Center</b>
            
            Every button below runs through the existing <code>CommandPipeline</code> and Android permission checks.
            
            • Phone calling: type any 7–15 digit phone number directly in chat.
            • Hardware actions requiring Android 10+ panels open the official system panel honestly.
        """.trimIndent()
        return TelegramRenderedMessage(
            textHtml = html,
            plainFallback = stripHtml(html),
            replyMarkup = InlineKeyboardMarkupDto(
                inlineKeyboard = listOf(
                    listOf(
                        InlineKeyboardButtonDto("Wi-Fi Settings", callbackData = CB_ACT_WIFI),
                        InlineKeyboardButtonDto("Bluetooth Settings", callbackData = CB_ACT_BT),
                    ),
                    listOf(
                        InlineKeyboardButtonDto("Flashlight On", callbackData = CB_ACT_FLASH_ON),
                        InlineKeyboardButtonDto("Flashlight Off", callbackData = CB_ACT_FLASH_OFF),
                    ),
                    listOf(
                        InlineKeyboardButtonDto("Lock Screen", callbackData = CB_ACT_LOCK),
                        InlineKeyboardButtonDto("End Active Call", callbackData = CB_ACT_CALL_END),
                    ),
                    listOf(
                        InlineKeyboardButtonDto("Battery", callbackData = CB_ACT_BATTERY),
                        InlineKeyboardButtonDto("Storage", callbackData = CB_ACT_STORAGE),
                    ),
                    listOf(
                        InlineKeyboardButtonDto("Installed Apps", callbackData = CB_ACT_APPS),
                        InlineKeyboardButtonDto("Emergency Stop", callbackData = CB_ACT_STOP),
                    ),
                    listOf(
                        InlineKeyboardButtonDto("« Main Menu", callbackData = CB_HOME),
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

    fun voiceMessageReceivedNotice(durationSeconds: Int): TelegramRenderedMessage {
        val html = """
            <b>${TARMSBrandSystem.Symbols.VOICE} Voice Note Received (${durationSeconds}s)</b>
            
            Telegram audio decoding/transcription is not enabled in this local-only build (no audio is uploaded to third-party servers and no background recording is used).
            
            Please type your command as text, or use the <b>Voice Intelligence</b> tab inside the T.A.R.M.S. Android app.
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

    fun voiceCommandResult(
        transcript: String,
        durationSeconds: Int,
        record: CommandExecutionRecord,
        style: TelegramResponseStyle,
    ): TelegramRenderedMessage {
        val base = commandResult(record, style)
        val safeTranscript = escapeHtml(transcript)
        val header = "<b>${TARMSBrandSystem.Symbols.VOICE} Voice Command (${durationSeconds}s)</b>\n" +
            "<i>Transcript:</i> “$safeTranscript”\n\n"
        val html = header + base.textHtml
        val plain = "Voice Command (${durationSeconds}s)\nTranscript: \"$transcript\"\n\n${base.plainFallback}"
        return base.copy(textHtml = html, plainFallback = plain)
    }

    fun voiceCommandErrorNotice(
        reason: String,
        durationSeconds: Int,
        emptySpeech: Boolean = false,
    ): TelegramRenderedMessage {
        val title = if (emptySpeech) {
            "No Speech Detected (${durationSeconds}s)"
        } else {
            "Voice Command Failed (${durationSeconds}s)"
        }
        val safeReason = escapeHtml(reason)
        val html = """
            <b>${TARMSBrandSystem.Symbols.VOICE} $title</b>
            
            $safeReason
            
            Please try again or send your command as text.
        """.trimIndent()
        return TelegramRenderedMessage(
            textHtml = html,
            plainFallback = stripHtml(html),
            replyMarkup = backToHomeKeyboard(extraRow = listOf(
                InlineKeyboardButtonDto("Voice Details", callbackData = CB_VOICE),
            )),
        )
    }

    fun taskMonitor(
        records: List<CommandExecutionRecord>,
        pollerStatus: PollerStatus,
    ): TelegramRenderedMessage {
        val recent = records.take(6)
        val df = SimpleDateFormat("HH:mm:ss", Locale.US)
        val html = buildString {
            append("<b>${TARMSBrandSystem.Symbols.TASKS} Live Task Monitor</b>\n")
            append("Poller: ${if (pollerStatus.isListening) "${TARMSBrandSystem.Symbols.ONLINE} Listening" else "${TARMSBrandSystem.Symbols.OFFLINE} Standby"}")
            append(" · Processed: ${pollerStatus.commandsProcessed} · Queued replies: ${pollerStatus.pendingRepliesCount}\n\n")
            if (recent.isEmpty()) {
                append("<i>No commands recorded in this session yet.</i>\nSend a command or tap a control below.")
            } else {
                recent.forEach { rec ->
                    val symbol = when (rec.status) {
                        CommandStatus.SUCCESS -> TARMSBrandSystem.Symbols.OK
                        CommandStatus.WAITING_FOR_PERMISSION -> TARMSBrandSystem.Symbols.WARN
                        CommandStatus.FAILED, CommandStatus.UNSUPPORTED, CommandStatus.CANCELLED -> TARMSBrandSystem.Symbols.FAIL
                        else -> TARMSBrandSystem.Symbols.ARROW
                    }
                    val ts = df.format(Date(rec.timestampEpochMs))
                    append("$symbol <b>${escapeHtml(rec.actionName)}</b> [<code>${rec.status.name}</code>] · $ts\n")
                    append("   <code>${escapeHtml(rec.commandId)}</code> — ${escapeHtml(rec.sanitizedCommandText.take(40))}\n")
                }
            }
        }
        return TelegramRenderedMessage(
            textHtml = html.take(TELEGRAM_TEXT_MAX),
            plainFallback = stripHtml(html).take(TELEGRAM_TEXT_MAX),
            replyMarkup = InlineKeyboardMarkupDto(
                inlineKeyboard = listOf(
                    listOf(
                        InlineKeyboardButtonDto("Refresh Tasks", callbackData = CB_TASKS),
                        InlineKeyboardButtonDto("Diagnostics", callbackData = CB_DIAG),
                    ),
                    listOf(
                        InlineKeyboardButtonDto("« Main Menu", callbackData = CB_HOME),
                    ),
                ),
            ),
        )
    }

    fun systemStatus(
        connected: Boolean,
        pollerStatus: PollerStatus,
        language: TelegramLanguagePreference,
        responseStyle: TelegramResponseStyle,
    ): TelegramRenderedMessage {
        val lastError = pollerStatus.lastPollError?.take(120) ?: "None"
        val html = """
            <b>${TARMSBrandSystem.Symbols.STATUS} System Status</b>
            
            <b>Telegram:</b> ${if (connected) "${TARMSBrandSystem.Symbols.ONLINE} Connected" else "${TARMSBrandSystem.Symbols.OFFLINE} Disconnected"}
            <b>Polling:</b> ${if (pollerStatus.isListening) "Active" else "Stopped"}
            <b>Last Update ID:</b> <code>${pollerStatus.lastUpdateId ?: "—"}</code>
            <b>Commands Processed:</b> ${pollerStatus.commandsProcessed}
            <b>Pending Replies:</b> ${pollerStatus.pendingRepliesCount}
            <b>Language:</b> ${escapeHtml(language.label)}
            <b>Response Style:</b> ${escapeHtml(responseStyle.label)}
            <b>Last Error:</b> <code>${escapeHtml(lastError)}</code>
            
            <i>${escapeHtml(TARMSBrandSystem.FOUNDER_CREDIT)}</i>
        """.trimIndent()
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
        val html = """
            <b>Language Preferences</b>
            
            Current: <b>${escapeHtml(current.label)}</b>
            
            Choose the preferred reply language for T.A.R.M.S. Telegram menus and status cards. Command understanding always supports Bangla, Banglish, and English.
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

    fun responseStyleMenu(current: TelegramResponseStyle): TelegramRenderedMessage {
        fun label(pref: TelegramResponseStyle, text: String) =
            if (current == pref) "✓ $text" else text
        val html = """
            <b>Response Style</b>
            
            Current: <b>${escapeHtml(current.label)}</b>
            
            • <b>Executive</b>: clean branded header + outcome + context
            • <b>Concise</b>: short single-line status result
            • <b>Technical</b>: includes command ID, action code, and translation engine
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
        val html = """
            <b>Settings &amp; Personalization</b>
            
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

    fun disconnectConfirmation(): TelegramRenderedMessage {
        val html = """
            <b>${TARMSBrandSystem.Symbols.WARN} Confirm Disconnect</b>
            
            Disconnecting clears the active Telegram session state and stops command polling until reconnected from the Android app.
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

    fun helpGuide(): TelegramRenderedMessage {
        val html = """
            <b>${TARMSBrandSystem.Symbols.HELP} ${TARMSBrandSystem.OFFICIAL_NAME} Command Guide</b>
            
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
            
            <i>${TARMSBrandSystem.Symbols.SHIELD} Call logs, SMS inbox, and full contact export remain blocked for privacy.</i>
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
    ): TelegramRenderedMessage {
        val label = when (stage) {
            CommandStatus.RECEIVED -> "Command received"
            CommandStatus.VALIDATING -> "Checking authorization"
            CommandStatus.TRANSLATING -> "Understanding your request"
            CommandStatus.EXECUTING -> "Executing authorized action"
            CommandStatus.WAITING_FOR_PERMISSION -> "Action requires your attention"
            CommandStatus.SUCCESS -> "Completed successfully"
            CommandStatus.FAILED -> "Action could not complete"
            CommandStatus.UNSUPPORTED -> "Action not supported"
            CommandStatus.CANCELLED -> "Action cancelled"
        }
        val symbol = when (stage) {
            CommandStatus.SUCCESS -> TARMSBrandSystem.Symbols.OK
            CommandStatus.WAITING_FOR_PERMISSION -> TARMSBrandSystem.Symbols.WARN
            CommandStatus.FAILED, CommandStatus.UNSUPPORTED, CommandStatus.CANCELLED -> TARMSBrandSystem.Symbols.FAIL
            else -> TARMSBrandSystem.Symbols.AI
        }
        val html = "$symbol <b>${escapeHtml(label)}</b>\n<code>${escapeHtml(sanitizedInput.take(120))}</code>"
        return TelegramRenderedMessage(
            textHtml = html,
            plainFallback = "[$stage] $label: ${sanitizedInput.take(120)}",
        )
    }

    fun commandResult(
        record: CommandExecutionRecord,
        style: TelegramResponseStyle,
    ): TelegramRenderedMessage {
        val codeSuffix = record.outcomeCode?.takeIf { it.isNotBlank() && it != record.status.name }
            ?.let { " / $it" }
            .orEmpty()
        val symbol = when (record.status) {
            CommandStatus.SUCCESS -> TARMSBrandSystem.Symbols.OK
            CommandStatus.WAITING_FOR_PERMISSION -> TARMSBrandSystem.Symbols.WARN
            CommandStatus.FAILED, CommandStatus.UNSUPPORTED, CommandStatus.CANCELLED -> TARMSBrandSystem.Symbols.FAIL
            else -> TARMSBrandSystem.Symbols.AI
        }
        val plain = "[${record.status.name}$codeSuffix] (${record.actionName})\n${record.resultMessage}"
        val html = when (style) {
            TelegramResponseStyle.CONCISE ->
                "$symbol <b>${escapeHtml(record.actionName)}</b> — ${escapeHtml(record.resultMessage)}"
            TelegramResponseStyle.TECHNICAL -> buildString {
                append("$symbol <b>[${record.status.name}${escapeHtml(codeSuffix)}]</b> <code>${escapeHtml(record.actionName)}</code>\n")
                append("${escapeHtml(record.resultMessage)}\n")
                append("\n<i>ID:</i> <code>${escapeHtml(record.commandId)}</code>")
                record.languageTag?.let { append(" · <i>Lang:</i> <code>${escapeHtml(it)}</code>") }
                record.translationSource?.let { append(" · <i>Engine:</i> <code>${escapeHtml(it)}</code>") }
            }
            TelegramResponseStyle.EXECUTIVE -> buildString {
                append("$symbol <b>${escapeHtml(record.actionName)}</b> · <code>${record.status.name}${escapeHtml(codeSuffix)}</code>\n\n")
                append(escapeHtml(record.resultMessage))
            }
        }
        return TelegramRenderedMessage(
            textHtml = html.take(TELEGRAM_TEXT_MAX),
            plainFallback = plain.take(TELEGRAM_TEXT_MAX),
            replyMarkup = InlineKeyboardMarkupDto(
                inlineKeyboard = listOf(
                    listOf(
                        InlineKeyboardButtonDto("Task Monitor", callbackData = CB_TASKS),
                        InlineKeyboardButtonDto("« Menu", callbackData = CB_HOME),
                    ),
                ),
            ),
        )
    }

    private fun backToHomeKeyboard(
        extraRow: List<InlineKeyboardButtonDto> = emptyList(),
    ): InlineKeyboardMarkupDto {
        val rows = mutableListOf<List<InlineKeyboardButtonDto>>()
        if (extraRow.isNotEmpty()) rows += extraRow
        rows += listOf(InlineKeyboardButtonDto("« Main Menu", callbackData = CB_HOME))
        return InlineKeyboardMarkupDto(inlineKeyboard = rows)
    }
}
