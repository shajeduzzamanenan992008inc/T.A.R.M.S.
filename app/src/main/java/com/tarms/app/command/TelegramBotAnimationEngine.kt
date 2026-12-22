package com.tarms.app.command

import com.tarms.app.domain.model.TelegramLanguagePreference
import com.tarms.app.networking.dto.InlineKeyboardMarkupDto
import com.tarms.app.presentation.brand.TARMSBrandSystem
import com.tarms.app.presentation.brand.TarmsVisualState

/**
 * 23 canonical T.A.R.M.S. Telegram Bot animation & motion states.
 *
 * Every state maps onto the single existing [TarmsVisualState] brand system
 * (no competing Compose animation engine) and defines Telegram-safe Unicode
 * animation frames, deterministic transition guards, and localized labels
 * across English, বাংলা (Bangla), and Banglish.
 *
 * IMPORTANT:
 * - Animation state NEVER determines command execution success.
 * - Animation failures NEVER block or fail command execution.
 * - All motion respects [reducedMotion] with readable static fallbacks.
 */
enum class TelegramBotMotionState(
    val visualState: TarmsVisualState,
    val symbol: String,
    val frames: List<String>,
    val progressBar: String,
    val progressStepLabel: String,
    val labelEn: String,
    val labelBn: String,
    val labelBanglish: String,
    val descriptionEn: String,
    val descriptionBn: String,
    val descriptionBanglish: String,
    val isTerminal: Boolean = false,
    val frameIntervalMs: Long = if (isTerminal) 0L else 1_200L,
) {
    BOT_STARTING(
        visualState = TarmsVisualState.BOOT_SEQUENCE,
        symbol = "◐",
        frames = listOf("◐", "◓", "◑", "◒"),
        progressBar = "▰▰▱▱▱▱▱▱▱▱",
        progressStepLabel = "INIT",
        labelEn = "Starting T.A.R.M.S.",
        labelBn = "T.A.R.M.S. চালু হচ্ছে",
        labelBanglish = "T.A.R.M.S. chalu hochhe",
        descriptionEn = "Initializing secure command engine and session state.",
        descriptionBn = "সুরক্ষিত কমান্ড ইঞ্জিন ও সেশন স্টেট চালু হচ্ছে।",
        descriptionBanglish = "Secure command engine o session state chalu hochhe.",
    ),
    CONNECTING(
        visualState = TarmsVisualState.RECONNECTING,
        symbol = "◌",
        frames = listOf("◌", "◎", "◉", "◎"),
        progressBar = "▰▰▰▰▱▱▱▱▱▱",
        progressStepLabel = "LINK",
        labelEn = "Connecting to Telegram",
        labelBn = "টেলিগ্রামে সংযুক্ত হচ্ছে",
        labelBanglish = "Telegram-e connect hochhe",
        descriptionEn = "Verifying owner-authorized HTTPS bot channel.",
        descriptionBn = "মালিক-অনুমোদিত HTTPS বট চ্যানেল যাচাই হচ্ছে।",
        descriptionBanglish = "Owner-authorized HTTPS bot channel verify hochhe.",
    ),
    CONNECTED(
        visualState = TarmsVisualState.SUCCESS,
        symbol = "◉",
        frames = listOf("◉", "●"),
        progressBar = "▰▰▰▰▰▰▰▰▰▰",
        progressStepLabel = "LIVE",
        labelEn = "Connected & Online",
        labelBn = "সংযুক্ত ও সক্রিয়",
        labelBanglish = "Connected & Online",
        descriptionEn = "T.A.R.M.S. Telegram bridge is active and owner-gated.",
        descriptionBn = "T.A.R.M.S. টেলিগ্রাম ব্রিজ সক্রিয় এবং মালিক-সুরক্ষিত।",
        descriptionBanglish = "T.A.R.M.S. Telegram bridge active ebong owner-gated.",
    ),
    DISCONNECTED(
        visualState = TarmsVisualState.DISCONNECTED,
        symbol = "○",
        frames = listOf("○"),
        progressBar = "▱▱▱▱▱▱▱▱▱▱",
        progressStepLabel = "OFF",
        labelEn = "Disconnected",
        labelBn = "বিচ্ছিন্ন",
        labelBanglish = "Disconnected",
        descriptionEn = "Telegram polling is stopped. Reconnect from the Android app.",
        descriptionBn = "টেলিগ্রাম পোলিং বন্ধ আছে। Android অ্যাপ থেকে পুনরায় সংযুক্ত করুন।",
        descriptionBanglish = "Telegram polling bondho ase. Android app theke abar connect korun.",
        isTerminal = true,
    ),
    IDLE(
        visualState = TarmsVisualState.IDLE_AMBIENT,
        symbol = "●",
        frames = listOf("●", "◉"),
        progressBar = "▰▰▰▰▰▰▰▰▰▰",
        progressStepLabel = "READY",
        labelEn = "Ready for Commands",
        labelBn = "কমান্ডের জন্য প্রস্তুত",
        labelBanglish = "Command-er jonno prostut",
        descriptionEn = "Standing by for authorized text, voice, or menu actions.",
        descriptionBn = "অনুমোদিত টেক্সট, ভয়েস বা মেনু অ্যাকশনের অপেক্ষায় আছে।",
        descriptionBanglish = "Authorized text, voice ba menu action-er opekkhay ase.",
    ),
    COMMAND_RECEIVED(
        visualState = TarmsVisualState.COMMAND_RECEIVED,
        symbol = "◈",
        frames = listOf("◈", "◆", "◈"),
        progressBar = "▰▰▱▱▱▱▱▱▱▱",
        progressStepLabel = "1/4",
        labelEn = "Command received",
        labelBn = "কমান্ড গৃহীত হয়েছে",
        labelBanglish = "Command received hoyese",
        descriptionEn = "Authorized request queued into the command pipeline.",
        descriptionBn = "অনুমোদিত অনুরোধটি কমান্ড পাইপলাইনে নেওয়া হয়েছে।",
        descriptionBanglish = "Authorized request command pipeline-e neoa hoyese.",
    ),
    COMMAND_PROCESSING(
        visualState = TarmsVisualState.VALIDATION,
        symbol = "◆",
        frames = listOf("◆", "◇", "◈", "◇"),
        progressBar = "▰▰▰▰▱▱▱▱▱▱",
        progressStepLabel = "2/4",
        labelEn = "Processing command",
        labelBn = "কমান্ড প্রসেস হচ্ছে",
        labelBanglish = "Command process hochhe",
        descriptionEn = "Validating owner permissions and action safety checks.",
        descriptionBn = "মালিকের অনুমতি ও অ্যাকশন নিরাপত্তা যাচাই হচ্ছে।",
        descriptionBanglish = "Owner permission o action safety check cholche.",
    ),
    AI_THINKING(
        visualState = TarmsVisualState.AI_THINKING,
        symbol = "✧",
        frames = listOf("✦", "✧", "◈", "✧"),
        progressBar = "▰▰▰▰▰▱▱▱▱▱",
        progressStepLabel = "AI",
        labelEn = "AI analyzing intent",
        labelBn = "AI কমান্ড বিশ্লেষণ করছে",
        labelBanglish = "AI intent analyze korche",
        descriptionEn = "Understanding English, Bangla, or Banglish command context.",
        descriptionBn = "বাংলা, Banglish বা English কমান্ডের উদ্দেশ্য বোঝা হচ্ছে।",
        descriptionBanglish = "Bangla, Banglish ba English command-er intent bujhte cheshta korche.",
    ),
    EXECUTING(
        visualState = TarmsVisualState.TASK_EXECUTION,
        symbol = "▸",
        frames = listOf("▹", "▸", "▶", "▸"),
        progressBar = "▰▰▰▰▰▰▰▰▱▱",
        progressStepLabel = "3/4",
        labelEn = "Executing action",
        labelBn = "অ্যাকশন কার্যকর হচ্ছে",
        labelBanglish = "Action execute hochhe",
        descriptionEn = "Running authorized Android action now.",
        descriptionBn = "অনুমোদিত Android অ্যাকশনটি এখন চালানো হচ্ছে।",
        descriptionBanglish = "Authorized Android action ekhon cholche.",
    ),
    WAITING_FOR_PERMISSION(
        visualState = TarmsVisualState.CONFIRMATION_REQUIRED,
        symbol = "⛨",
        frames = listOf("⛨", "!", "⛨"),
        progressBar = "▰▰▰▰▰▰▱▱▱▱",
        progressStepLabel = "HOLD",
        labelEn = "Waiting for permission",
        labelBn = "অনুমতির অপেক্ষায়",
        labelBanglish = "Permission-er opekkhay",
        descriptionEn = "Android permission or user confirmation is required to finish.",
        descriptionBn = "সম্পন্ন করতে Android পারমিশন বা আপনার নিশ্চিতকরণ প্রয়োজন।",
        descriptionBanglish = "Complete korte Android permission ba apnar approval dorkar.",
        isTerminal = true,
    ),
    SUCCESS(
        visualState = TarmsVisualState.SUCCESS,
        symbol = "✓",
        frames = listOf("✓"),
        progressBar = "▰▰▰▰▰▰▰▰▰▰",
        progressStepLabel = "4/4",
        labelEn = "Completed successfully",
        labelBn = "সফলভাবে সম্পন্ন হয়েছে",
        labelBanglish = "Sofolvabe complete hoyese",
        descriptionEn = "Requested action finished cleanly on the device.",
        descriptionBn = "অনুরোধকৃত অ্যাকশন ডিভাইসে সফলভাবে সম্পন্ন হয়েছে।",
        descriptionBanglish = "Requested action device-e sofolvabe shesh hoyese.",
        isTerminal = true,
    ),
    FAILED(
        visualState = TarmsVisualState.ERROR,
        symbol = "×",
        frames = listOf("×"),
        progressBar = "▰▰▰▰▰▰▰▰▰×",
        progressStepLabel = "FAIL",
        labelEn = "Action failed",
        labelBn = "অ্যাকশন ব্যর্থ হয়েছে",
        labelBanglish = "Action failed hoyese",
        descriptionEn = "The action could not complete. Review the safe reason below.",
        descriptionBn = "অ্যাকশনটি সম্পন্ন করা যায়নি। নিচের নিরাপদ কারণটি দেখুন।",
        descriptionBanglish = "Action complete kora jayni. Nicher safe karon dekhen.",
        isTerminal = true,
    ),
    UNSUPPORTED(
        visualState = TarmsVisualState.DISCONNECTED,
        symbol = "⊘",
        frames = listOf("⊘"),
        progressBar = "▱▱▱▱▱⊘▱▱▱▱",
        progressStepLabel = "N/A",
        labelEn = "Unsupported command",
        labelBn = "অসমর্থিত কমান্ড",
        labelBanglish = "Unsupported command",
        descriptionEn = "This command is not supported or blocked for device safety.",
        descriptionBn = "এই কমান্ডটি সমর্থিত নয় অথবা নিরাপত্তার জন্য ব্লক করা হয়েছে।",
        descriptionBanglish = "Ei command-ti supported noy ba safety-er jonno blocked.",
        isTerminal = true,
    ),
    VOICE_LISTENING(
        visualState = TarmsVisualState.LISTENING,
        symbol = "◉",
        frames = listOf("▁▃▁", "▂▅▂", "▃▇▃", "▂▅▂"),
        progressBar = "▰▰▰▱▱▱▱▱▱▱",
        progressStepLabel = "MIC",
        labelEn = "Listening for voice",
        labelBn = "ভয়েস শোনা হচ্ছে",
        labelBanglish = "Voice shona hochhe",
        descriptionEn = "Capturing authorized voice command input.",
        descriptionBn = "অনুমোদিত ভয়েস কমান্ড গ্রহণ করা হচ্ছে।",
        descriptionBanglish = "Authorized voice command neoa hochhe.",
    ),
    VOICE_PROCESSING(
        visualState = TarmsVisualState.VOICE_PROCESSING,
        symbol = "◎",
        frames = listOf("▂▄▂", "▄▆▄", "▆█▆", "▄▆▄"),
        progressBar = "▰▰▰▰▰▰▱▱▱▱",
        progressStepLabel = "STT",
        labelEn = "Processing voice note",
        labelBn = "ভয়েস নোট প্রসেস হচ্ছে",
        labelBanglish = "Voice note process hochhe",
        descriptionEn = "Transcribing audio securely before validating command.",
        descriptionBn = "কমান্ড যাচাইয়ের আগে অডিও নিরাপদে ট্রান্সক্রাইব করা হচ্ছে।",
        descriptionBanglish = "Command verify-er age audio securely transcribe hochhe.",
    ),
    AUTOMATION_RUNNING(
        visualState = TarmsVisualState.TASK_PROGRESS,
        symbol = "⟳",
        frames = listOf("◐", "◓", "◑", "◒"),
        progressBar = "▰▰▰▰▰▱▱▱▱▱",
        progressStepLabel = "FLOW",
        labelEn = "Automation running",
        labelBn = "অটোমেশন চলছে",
        labelBanglish = "Automation cholche",
        descriptionEn = "Executing workflow steps sequentially with safety checks.",
        descriptionBn = "নিরাপত্তা যাচাইসহ অটোমেশনের ধাপগুলো একে একে চলছে।",
        descriptionBanglish = "Safety check-shoho workflow step gulo cholche.",
    ),
    AUTOMATION_COMPLETED(
        visualState = TarmsVisualState.SUCCESS,
        symbol = "✓",
        frames = listOf("✓"),
        progressBar = "▰▰▰▰▰▰▰▰▰▰",
        progressStepLabel = "DONE",
        labelEn = "Automation completed",
        labelBn = "অটোমেশন সম্পন্ন হয়েছে",
        labelBanglish = "Automation complete hoyese",
        descriptionEn = "All workflow steps finished successfully.",
        descriptionBn = "অটোমেশনের সবগুলো ধাপ সফলভাবে সম্পন্ন হয়েছে।",
        descriptionBanglish = "Shob workflow step sofolvabe shesh hoyese.",
        isTerminal = true,
    ),
    AUTOMATION_FAILED(
        visualState = TarmsVisualState.ERROR,
        symbol = "×",
        frames = listOf("×"),
        progressBar = "▰▰▰▰▰▰▰▰▰×",
        progressStepLabel = "STOP",
        labelEn = "Automation failed",
        labelBn = "অটোমেশন ব্যর্থ হয়েছে",
        labelBanglish = "Automation failed hoyese",
        descriptionEn = "Workflow halted safely due to a step failure.",
        descriptionBn = "একটি ধাপ ব্যর্থ হওয়ায় অটোমেশন নিরাপদে থামানো হয়েছে।",
        descriptionBanglish = "Ekti step fail koray automation safely theme gese.",
        isTerminal = true,
    ),
    RETRYING(
        visualState = TarmsVisualState.RECONNECTING,
        symbol = "↻",
        frames = listOf("↻", "⟳", "↻"),
        progressBar = "▰▰▰▰▱▱▱▱▱▱",
        progressStepLabel = "RETRY",
        labelEn = "Retrying safely",
        labelBn = "পুনরায় চেষ্টা করা হচ্ছে",
        labelBanglish = "Abar try kora hochhe",
        descriptionEn = "Transient error detected. Retrying with backoff (no repeat execution).",
        descriptionBn = "সাময়িক ত্রুটি হয়েছে। ব্যাকঅফসহ পুনরায় চেষ্টা চলছে (অ্যাকশন আবার চলবে না)।",
        descriptionBanglish = "Temporary error hoyese. Backoff diye abar try hochhe (action repeat hobe na).",
    ),
    DELIVERY_PENDING(
        visualState = TarmsVisualState.TASK_PROGRESS,
        symbol = "◷",
        frames = listOf("◴", "◷", "◶", "◵"),
        progressBar = "▰▰▰▰▰▰▰▱▱▱",
        progressStepLabel = "QUEUE",
        labelEn = "Reply delivery pending",
        labelBn = "রিপ্লাই পাঠানো অপেক্ষমাণ",
        labelBanglish = "Reply delivery pending",
        descriptionEn = "Result saved locally and queued for Telegram delivery retry.",
        descriptionBn = "ফলাফলটি সংরক্ষিত আছে এবং টেলিগ্রামে পাঠানোর জন্য কিউতে রাখা হয়েছে।",
        descriptionBanglish = "Result saved ase ebong Telegram retry queue-te rakha hoyese.",
    ),
    DELIVERY_FAILED(
        visualState = TarmsVisualState.ERROR,
        symbol = "⚠",
        frames = listOf("⚠"),
        progressBar = "▰▰▰▰▰▰▰▰▰!",
        progressStepLabel = "ERR",
        labelEn = "Reply delivery failed",
        labelBn = "রিপ্লাই পাঠানো ব্যর্থ",
        labelBanglish = "Reply pathano fail hoyese",
        descriptionEn = "Could not deliver reply after maximum retries. Check diagnostics.",
        descriptionBn = "সর্বোচ্চ চেষ্টার পরও রিপ্লাই পাঠানো যায়নি। ডায়াগনস্টিকস দেখুন।",
        descriptionBanglish = "Maximum retry-er poreo reply pathano jayni. Diagnostics dekhun.",
        isTerminal = true,
    ),
    SECURITY_ALERT(
        visualState = TarmsVisualState.WARNING,
        symbol = "🛡",
        frames = listOf("🛡", "!"),
        progressBar = "▰▰▰!▰▰▰!▰▰",
        progressStepLabel = "SEC",
        labelEn = "Security alert",
        labelBn = "নিরাপত্তা সতর্কতা",
        labelBanglish = "Security alert",
        descriptionEn = "Unauthorized or policy-blocked request rejected before execution.",
        descriptionBn = "অননুমোদিত বা নিষিদ্ধ অনুরোধ কার্যকর হওয়ার আগেই প্রত্যাখ্যান করা হয়েছে।",
        descriptionBanglish = "Unauthorized ba blocked request execute howar agei reject kora hoyese.",
        isTerminal = true,
    ),
    SHUTTING_DOWN(
        visualState = TarmsVisualState.SHUTDOWN,
        symbol = "■",
        frames = listOf("▰", "▪", "▫", "■"),
        progressBar = "▰▰▰▰▰▰▱▱▱▱",
        progressStepLabel = "EXIT",
        labelEn = "Shutting down",
        labelBn = "বন্ধ হচ্ছে",
        labelBanglish = "Bondho hochhe",
        descriptionEn = "Stopping polling safely and preserving queued delivery state.",
        descriptionBn = "পোলিং নিরাপদে বন্ধ করা হচ্ছে এবং কিউয়ের তথ্য সংরক্ষণ করা হচ্ছে।",
        descriptionBanglish = "Polling safely bondho hochhe ebong queue state saved rakha hochhe.",
        isTerminal = true,
    );

    fun label(language: TelegramLanguagePreference): String = when (language) {
        TelegramLanguagePreference.BANGLA -> labelBn
        TelegramLanguagePreference.BANGLISH -> labelBanglish
        TelegramLanguagePreference.ENGLISH,
        TelegramLanguagePreference.AUTO,
        -> labelEn
    }

    fun description(language: TelegramLanguagePreference): String = when (language) {
        TelegramLanguagePreference.BANGLA -> descriptionBn
        TelegramLanguagePreference.BANGLISH -> descriptionBanglish
        TelegramLanguagePreference.ENGLISH,
        TelegramLanguagePreference.AUTO,
        -> descriptionEn
    }
}

/**
 * Centralized, deterministic Telegram motion rendering & transition engine.
 *
 * Uses only Telegram-supported Unicode symbols, progress bars, HTML formatting,
 * safe plain-text fallbacks, and message-edit deduplication.
 */
object TelegramBotAnimationEngine {

    /** Minimum interval between live Telegram progress edits to respect Bot API rate limits. */
    const val MIN_PROGRESS_EDIT_INTERVAL_MS: Long = 1_200L

    /** Hard ceiling of intermediate progress edits per single command (prevents chat spam). */
    const val MAX_PROGRESS_EDITS_PER_COMMAND: Int = 4

    /** Static accessible frame selector when [reducedMotion] is enabled. */
    fun frameAt(
        state: TelegramBotMotionState,
        frameIndex: Int = 0,
        reducedMotion: Boolean = false,
    ): String {
        if (state.frames.isEmpty()) return state.symbol
        if (reducedMotion) return state.frames.first()
        val safeIdx = ((frameIndex % state.frames.size) + state.frames.size) % state.frames.size
        return state.frames[safeIdx]
    }

    /**
     * Truthful progress bar for workflow steps (`completed/total`) without fabricating percentages.
     */
    fun realStepProgressBar(completedSteps: Int, totalSteps: Int, width: Int = 10): String {
        if (totalSteps <= 0) return "▱".repeat(width)
        val clamped = completedSteps.coerceIn(0, totalSteps)
        val filled = ((clamped.toDouble() / totalSteps.toDouble()) * width).toInt().coerceIn(0, width)
        return "▰".repeat(filled) + "▱".repeat(width - filled)
    }

    fun fromCommandStatus(status: CommandStatus): TelegramBotMotionState = when (status) {
        CommandStatus.RECEIVED -> TelegramBotMotionState.COMMAND_RECEIVED
        CommandStatus.VALIDATING -> TelegramBotMotionState.COMMAND_PROCESSING
        CommandStatus.TRANSLATING -> TelegramBotMotionState.AI_THINKING
        CommandStatus.EXECUTING -> TelegramBotMotionState.EXECUTING
        CommandStatus.WAITING_FOR_PERMISSION -> TelegramBotMotionState.WAITING_FOR_PERMISSION
        CommandStatus.SUCCESS -> TelegramBotMotionState.SUCCESS
        CommandStatus.FAILED -> TelegramBotMotionState.FAILED
        CommandStatus.UNSUPPORTED -> TelegramBotMotionState.UNSUPPORTED
        CommandStatus.CANCELLED -> TelegramBotMotionState.DISCONNECTED
    }

    fun fromAutomationRunState(state: AutomationRunState): TelegramBotMotionState = when (state) {
        AutomationRunState.IDLE -> TelegramBotMotionState.IDLE
        AutomationRunState.RUNNING -> TelegramBotMotionState.AUTOMATION_RUNNING
        AutomationRunState.PAUSED -> TelegramBotMotionState.DELIVERY_PENDING
        AutomationRunState.AWAITING_CONFIRMATION -> TelegramBotMotionState.WAITING_FOR_PERMISSION
        AutomationRunState.COMPLETED -> TelegramBotMotionState.AUTOMATION_COMPLETED
        AutomationRunState.CANCELLED -> TelegramBotMotionState.DISCONNECTED
        AutomationRunState.FAILED -> TelegramBotMotionState.AUTOMATION_FAILED
    }

    /**
     * Deterministic state transition guard preventing illegal regressions within a single
     * command lifecycle (e.g., terminal `FAILED` cannot transition into `SUCCESS`).
     */
    fun canTransition(from: TelegramBotMotionState, to: TelegramBotMotionState): Boolean {
        if (from == to) return true
        // Global recovery/lifecycle states allowed from active states
        if (to == TelegramBotMotionState.SHUTTING_DOWN || to == TelegramBotMotionState.SECURITY_ALERT) {
            return true
        }
        return when (from) {
            TelegramBotMotionState.BOT_STARTING -> to in setOf(
                TelegramBotMotionState.CONNECTING,
                TelegramBotMotionState.DISCONNECTED,
                TelegramBotMotionState.FAILED,
            )
            TelegramBotMotionState.CONNECTING -> to in setOf(
                TelegramBotMotionState.CONNECTED,
                TelegramBotMotionState.RETRYING,
                TelegramBotMotionState.DISCONNECTED,
                TelegramBotMotionState.FAILED,
            )
            TelegramBotMotionState.CONNECTED -> to in setOf(
                TelegramBotMotionState.IDLE,
                TelegramBotMotionState.COMMAND_RECEIVED,
                TelegramBotMotionState.VOICE_LISTENING,
                TelegramBotMotionState.AUTOMATION_RUNNING,
                TelegramBotMotionState.RETRYING,
                TelegramBotMotionState.DISCONNECTED,
            )
            TelegramBotMotionState.IDLE -> to in setOf(
                TelegramBotMotionState.COMMAND_RECEIVED,
                TelegramBotMotionState.VOICE_LISTENING,
                TelegramBotMotionState.VOICE_PROCESSING,
                TelegramBotMotionState.AUTOMATION_RUNNING,
                TelegramBotMotionState.CONNECTING,
                TelegramBotMotionState.RETRYING,
                TelegramBotMotionState.DISCONNECTED,
                TelegramBotMotionState.DELIVERY_PENDING,
                TelegramBotMotionState.DELIVERY_FAILED,
            )
            TelegramBotMotionState.COMMAND_RECEIVED -> to in setOf(
                TelegramBotMotionState.COMMAND_PROCESSING,
                TelegramBotMotionState.AI_THINKING,
                TelegramBotMotionState.EXECUTING,
                TelegramBotMotionState.WAITING_FOR_PERMISSION,
                TelegramBotMotionState.SUCCESS,
                TelegramBotMotionState.FAILED,
                TelegramBotMotionState.UNSUPPORTED,
                TelegramBotMotionState.DELIVERY_PENDING,
                TelegramBotMotionState.DELIVERY_FAILED,
            )
            TelegramBotMotionState.COMMAND_PROCESSING -> to in setOf(
                TelegramBotMotionState.AI_THINKING,
                TelegramBotMotionState.EXECUTING,
                TelegramBotMotionState.WAITING_FOR_PERMISSION,
                TelegramBotMotionState.SUCCESS,
                TelegramBotMotionState.FAILED,
                TelegramBotMotionState.UNSUPPORTED,
            )
            TelegramBotMotionState.AI_THINKING -> to in setOf(
                TelegramBotMotionState.COMMAND_PROCESSING,
                TelegramBotMotionState.EXECUTING,
                TelegramBotMotionState.WAITING_FOR_PERMISSION,
                TelegramBotMotionState.SUCCESS,
                TelegramBotMotionState.FAILED,
                TelegramBotMotionState.UNSUPPORTED,
            )
            TelegramBotMotionState.EXECUTING -> to in setOf(
                TelegramBotMotionState.WAITING_FOR_PERMISSION,
                TelegramBotMotionState.SUCCESS,
                TelegramBotMotionState.FAILED,
                TelegramBotMotionState.UNSUPPORTED,
                TelegramBotMotionState.DELIVERY_PENDING,
                TelegramBotMotionState.DELIVERY_FAILED,
            )
            TelegramBotMotionState.VOICE_LISTENING -> to in setOf(
                TelegramBotMotionState.VOICE_PROCESSING,
                TelegramBotMotionState.COMMAND_RECEIVED,
                TelegramBotMotionState.FAILED,
                TelegramBotMotionState.IDLE,
            )
            TelegramBotMotionState.VOICE_PROCESSING -> to in setOf(
                TelegramBotMotionState.COMMAND_RECEIVED,
                TelegramBotMotionState.AI_THINKING,
                TelegramBotMotionState.EXECUTING,
                TelegramBotMotionState.SUCCESS,
                TelegramBotMotionState.FAILED,
                TelegramBotMotionState.UNSUPPORTED,
            )
            TelegramBotMotionState.AUTOMATION_RUNNING -> to in setOf(
                TelegramBotMotionState.WAITING_FOR_PERMISSION,
                TelegramBotMotionState.AUTOMATION_COMPLETED,
                TelegramBotMotionState.AUTOMATION_FAILED,
                TelegramBotMotionState.DISCONNECTED,
            )
            TelegramBotMotionState.RETRYING -> to in setOf(
                TelegramBotMotionState.CONNECTING,
                TelegramBotMotionState.CONNECTED,
                TelegramBotMotionState.IDLE,
                TelegramBotMotionState.DELIVERY_PENDING,
                TelegramBotMotionState.DELIVERY_FAILED,
                TelegramBotMotionState.DISCONNECTED,
            )
            TelegramBotMotionState.DELIVERY_PENDING -> to in setOf(
                TelegramBotMotionState.RETRYING,
                TelegramBotMotionState.SUCCESS,
                TelegramBotMotionState.DELIVERY_FAILED,
                TelegramBotMotionState.IDLE,
            )
            // Bot-level terminal/disconnect states can restart the session cleanly.
            TelegramBotMotionState.DISCONNECTED -> to in setOf(
                TelegramBotMotionState.BOT_STARTING,
                TelegramBotMotionState.CONNECTING,
            )
            TelegramBotMotionState.SHUTTING_DOWN -> to == TelegramBotMotionState.DISCONNECTED
            // Command terminal states never flip to another command outcome.
            TelegramBotMotionState.SUCCESS,
            TelegramBotMotionState.FAILED,
            TelegramBotMotionState.UNSUPPORTED,
            TelegramBotMotionState.WAITING_FOR_PERMISSION,
            TelegramBotMotionState.AUTOMATION_COMPLETED,
            TelegramBotMotionState.AUTOMATION_FAILED,
            TelegramBotMotionState.DELIVERY_FAILED,
            TelegramBotMotionState.SECURITY_ALERT,
            -> false
        }
    }

    /**
     * Generates a stable content fingerprint used to suppress duplicate `editMessageText` calls
     * that would flicker or trigger Telegram HTTP 400 "message is not modified".
     */
    fun fingerprint(message: TelegramRenderedMessage): String =
        "${message.textHtml.hashCode()}:${message.replyMarkup?.inlineKeyboard?.size ?: 0}"

    fun shouldEmitProgressEdit(previousFingerprint: String?, candidate: TelegramRenderedMessage): Boolean =
        previousFingerprint == null || previousFingerprint != fingerprint(candidate)

    /**
     * Builds a complete, accessible, HTML-escaped Telegram status card for any of the 23 states.
     */
    fun renderStateCard(
        state: TelegramBotMotionState,
        detail: String? = null,
        language: TelegramLanguagePreference = TelegramLanguagePreference.ENGLISH,
        frameIndex: Int = 0,
        reducedMotion: Boolean = false,
        progressOverride: String? = null,
        replyMarkup: InlineKeyboardMarkupDto? = null,
    ): TelegramRenderedMessage {
        val frame = frameAt(state, frameIndex, reducedMotion)
        val bar = progressOverride?.takeIf { it.isNotBlank() } ?: state.progressBar
        val safeTitle = TelegramMessageTemplates.escapeHtml(state.label(language))
        val safeDesc = TelegramMessageTemplates.escapeHtml(state.description(language))
        val safeDetail = detail?.takeIf { it.isNotBlank() }?.let { TelegramMessageTemplates.escapeHtml(it.take(600)) }
        val html = TelegramMessageTemplates.truncateHtmlSafely(
            buildString {
                append("$frame <b>$safeTitle</b>\n")
                append("<code>[$bar]</code> <i>${state.progressStepLabel}</i>\n")
                append(safeDesc)
                if (safeDetail != null) {
                    append("\n\n$safeDetail")
                }
                append("\n<i>${TelegramMessageTemplates.escapeHtml(TARMSBrandSystem.OFFICIAL_NAME)}</i>")
            },
            TelegramMessageTemplates.TELEGRAM_TEXT_MAX,
        )
        val plain = buildString {
            append("[${state.name}] ${state.label(language)}\n")
            append("[$bar] ${state.progressStepLabel}\n")
            append(state.description(language))
            if (!detail.isNullOrBlank()) {
                append("\n\n${detail.take(600)}")
            }
            append("\n${TARMSBrandSystem.OFFICIAL_NAME}")
        }.take(TelegramMessageTemplates.TELEGRAM_TEXT_MAX)
        return TelegramRenderedMessage(
            textHtml = html,
            plainFallback = plain,
            replyMarkup = replyMarkup,
        )
    }

    /**
     * Canonical 4-step command lifecycle sequence:
     * `COMMAND_RECEIVED → COMMAND_PROCESSING → EXECUTING → finalState`.
     */
    fun commandLifecycleStates(finalState: TelegramBotMotionState): List<TelegramBotMotionState> =
        listOf(
            TelegramBotMotionState.COMMAND_RECEIVED,
            TelegramBotMotionState.COMMAND_PROCESSING,
            TelegramBotMotionState.EXECUTING,
            finalState,
        )

    /** Canonical startup sequence displayed during bot boot & connection. */
    fun startupSequenceStates(): List<TelegramBotMotionState> =
        listOf(
            TelegramBotMotionState.BOT_STARTING,
            TelegramBotMotionState.CONNECTING,
            TelegramBotMotionState.CONNECTED,
        )

    /** Enforces the per-command progress edit ceiling to prevent API flooding. */
    fun isWithinProgressBudget(editsEmitted: Int): Boolean =
        editsEmitted in 0..MAX_PROGRESS_EDITS_PER_COMMAND

    /** Uniform Telegram HTML header block used across welcome and status cards. */
    fun headerBlock(title: String, subtitle: String? = null): String = buildString {
        append("<code>${TARMSBrandSystem.Symbols.DIVIDER}</code>\n")
        append("<b>${TelegramMessageTemplates.escapeHtml(title)}</b>\n")
        if (!subtitle.isNullOrBlank()) {
            append("<i>${TelegramMessageTemplates.escapeHtml(subtitle)}</i>\n")
        }
        append("<code>${TARMSBrandSystem.Symbols.DIVIDER}</code>")
    }

    /** Effective cadence respecting reduced-motion accessibility preference. */
    fun effectiveFrameIntervalMs(state: TelegramBotMotionState, reducedMotion: Boolean): Long =
        if (reducedMotion || state.isTerminal) 0L else state.frameIntervalMs

    /** Compact single-line cosmic progress header reusable across message templates. */
    fun compactStatusLine(
        state: TelegramBotMotionState,
        language: TelegramLanguagePreference = TelegramLanguagePreference.ENGLISH,
        frameIndex: Int = 0,
        reducedMotion: Boolean = false,
    ): String {
        val frame = frameAt(state, frameIndex, reducedMotion)
        return "$frame ${state.label(language)} · [${state.progressBar}] ${state.progressStepLabel}"
    }

    /**
     * Truthful, action-context progress hint shown during intermediate lifecycle steps.
     * Never claims success before execution finishes.
     */
    fun contextAwareProgressHint(
        commandText: String,
        stage: CommandStatus,
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
    ): String {
        val normalized = commandText.trim().lowercase()
        val domain = when {
            normalized.contains("youtube") || normalized.contains("open ") || normalized.contains("kholo") ||
                normalized.contains("খোলো") || normalized.contains("চালু") || normalized.contains("chalao") -> "app"
            normalized.contains("flashlight") || normalized.contains("torch") ||
                normalized.contains("টর্চ") || normalized.contains("ফ্ল্যাশলাইট") || normalized.contains("লাইট") ||
                normalized.contains("jalao") || normalized.contains("jalai") -> "flashlight"
            normalized.contains("wifi") || normalized.contains("wi-fi") ||
                normalized.contains("waifai") || normalized.contains("ওয়াইফাই") || normalized.contains("ওয়াইফাই") -> "wifi"
            normalized.contains("bluetooth") || normalized.contains("ব্লুটুথ") -> "bluetooth"
            normalized.contains("battery") || normalized.contains("ব্যাটারি") || normalized.contains("চার্জ") -> "battery"
            normalized.contains("storage") || normalized.contains("স্টোরেজ") || normalized.contains("মেমোরি") -> "storage"
            normalized.contains("volume") || normalized.contains("brightness") ||
                normalized.contains("ভলিউম") || normalized.contains("ব্রাইটনেস") ||
                normalized.contains("barao") || normalized.contains("barai") ||
                normalized.contains("komao") || normalized.contains("komai") -> "device"
            normalized.contains("call") || normalized.contains("কল") -> "call"
            normalized.contains("lock") || normalized.contains("লক") -> "lock"
            else -> "general"
        }
        return when (language) {
            TelegramLanguagePreference.BANGLA -> when (stage) {
                CommandStatus.RECEIVED -> when (domain) {
                    "app" -> "অ্যাপ খোলার অনুরোধ গ্রহণ করা হয়েছে"
                    "flashlight" -> "ফ্ল্যাশলাইট অনুরোধ গ্রহণ করা হয়েছে"
                    "wifi", "bluetooth" -> "কানেক্টিভিটি সেটিংস অনুরোধ গ্রহণ করা হয়েছে"
                    "call" -> "কল অনুরোধ গ্রহণ করা হয়েছে"
                    "battery", "storage" -> "ডিভাইস তথ্য যাচাই অনুরোধ গ্রহণ করা হয়েছে"
                    else -> "অনুরোধটি নিরাপদ কিউতে গ্রহণ করা হয়েছে"
                }
                CommandStatus.VALIDATING -> "মালিকের অনুমতি ও নিরাপত্তা নীতি যাচাই হচ্ছে"
                CommandStatus.TRANSLATING -> "কমান্ডের উদ্দেশ্য বিশ্লেষণ করা হচ্ছে"
                CommandStatus.EXECUTING -> when (domain) {
                    "app" -> "Android-এ অ্যাপ চালানোর চেষ্টা চলছে"
                    "flashlight" -> "ফ্ল্যাশলাইট অবস্থা পরিবর্তন করা হচ্ছে"
                    "battery", "storage" -> "ডিভাইসের বর্তমান তথ্য পড়া হচ্ছে"
                    else -> "অনুমোদিত Android অ্যাকশন চালানো হচ্ছে"
                }
                else -> fromCommandStatus(stage).description(language)
            }
            TelegramLanguagePreference.BANGLISH -> when (stage) {
                CommandStatus.RECEIVED -> when (domain) {
                    "app" -> "App open request receive hoyese"
                    "flashlight" -> "Flashlight request receive hoyese"
                    "wifi", "bluetooth" -> "Settings request receive hoyese"
                    "call" -> "Call request receive hoyese"
                    "battery", "storage" -> "Device info check request receive hoyese"
                    else -> "Request secure queue-te receive hoyese"
                }
                CommandStatus.VALIDATING -> "Owner auth o safety policy check cholche"
                CommandStatus.TRANSLATING -> "Command intent analyze hochhe"
                CommandStatus.EXECUTING -> when (domain) {
                    "app" -> "Android-e app launch attempt cholche"
                    "flashlight" -> "Flashlight state update hochhe"
                    "battery", "storage" -> "Current device info pora hochhe"
                    else -> "Authorized Android action run hochhe"
                }
                else -> fromCommandStatus(stage).description(language)
            }
            else -> when (stage) {
                CommandStatus.RECEIVED -> when (domain) {
                    "app" -> "Preparing app launch request"
                    "flashlight" -> "Preparing flashlight control request"
                    "wifi", "bluetooth" -> "Preparing connectivity settings request"
                    "call" -> "Preparing call control request"
                    "battery", "storage" -> "Preparing device status check"
                    else -> "Preparing authorized request"
                }
                CommandStatus.VALIDATING -> "Checking owner authorization and safety rules"
                CommandStatus.TRANSLATING -> "Resolving command intent safely"
                CommandStatus.EXECUTING -> when (domain) {
                    "app" -> "Launching requested app on Android"
                    "flashlight" -> "Updating device flashlight state"
                    "battery", "storage" -> "Reading current device status"
                    else -> "Running authorized Android action"
                }
                else -> fromCommandStatus(stage).description(language)
            }
        }
    }

    /**
     * Maps command statuses, outcome codes, or safe error strings to the canonical
     * 7-category smart actionable error taxonomy.
     */
    fun classifySmartError(
        status: CommandStatus? = null,
        outcomeCode: String? = null,
        message: String? = null,
    ): SmartErrorCategory {
        val code = outcomeCode.orEmpty().uppercase()
        val msg = message.orEmpty().lowercase()
        return when {
            status == CommandStatus.WAITING_FOR_PERMISSION ||
                code == OutcomeCodes.PERMISSION_REQUIRED ||
                code == OutcomeCodes.OWNER_ACTION_REQUIRED ||
                msg.contains("permission") -> SmartErrorCategory.PERMISSION_REQUIRED
            status == CommandStatus.UNSUPPORTED ||
                code == OutcomeCodes.UNSUPPORTED ||
                msg.contains("unsupported") ||
                msg.contains("not supported") -> SmartErrorCategory.UNSUPPORTED
            code == OutcomeCodes.AMBIGUOUS ||
                msg.contains("invalid") ||
                msg.contains("empty speech") ||
                msg.contains("no speech") ||
                msg.contains("could not understand") -> SmartErrorCategory.INVALID_INPUT
            msg.contains("queued for retry") ||
                msg.contains("pending delivery") ||
                msg.contains("delivery pending") -> SmartErrorCategory.DELIVERY_PENDING
            msg.contains("telegram api") ||
                msg.contains("http 4") ||
                msg.contains("http 5") ||
                msg.contains("bot api") -> SmartErrorCategory.TELEGRAM_API_FAILURE
            code == OutcomeCodes.NETWORK_ERROR ||
                code == OutcomeCodes.TIMEOUT ||
                msg.contains("network") ||
                msg.contains("timeout") ||
                msg.contains("connection") ||
                msg.contains("unreachable") -> SmartErrorCategory.NETWORK_INTERRUPTION
            else -> SmartErrorCategory.EXECUTION_FAILURE
        }
    }
}

/**
 * 7 canonical smart actionable error categories for Telegram replies.
 * Every category maps to clear localized recovery guidance without exposing stack traces or secrets.
 */
enum class SmartErrorCategory(
    val motionState: TelegramBotMotionState,
    val titleEn: String,
    val titleBn: String,
    val titleBanglish: String,
    val actionHintEn: String,
    val actionHintBn: String,
    val actionHintBanglish: String,
) {
    UNSUPPORTED(
        motionState = TelegramBotMotionState.UNSUPPORTED,
        titleEn = "Unsupported Command",
        titleBn = "অসমর্থিত কমান্ড",
        titleBanglish = "Unsupported Command",
        actionHintEn = "Open Help & Guide or send a supported command like 'battery status' or 'Wi-Fi settings'.",
        actionHintBn = "সাহায্য গাইড দেখুন অথবা 'battery status' বা 'Wi-Fi settings' এর মতো সমর্থিত কমান্ড লিখুন।",
        actionHintBanglish = "Help guide dekhun ba 'battery status' ba 'Wi-Fi settings' er moto supported command likhun.",
    ),
    PERMISSION_REQUIRED(
        motionState = TelegramBotMotionState.WAITING_FOR_PERMISSION,
        titleEn = "Permission Required",
        titleBn = "অনুমতি প্রয়োজন",
        titleBanglish = "Permission Dorkar",
        actionHintEn = "Tap Permissions to inspect status, then grant the required Android permission inside the T.A.R.M.S. app.",
        actionHintBn = "অবস্থা দেখতে Permissions বাটনে ট্যাপ করুন এবং T.A.R.M.S. অ্যাপ থেকে প্রয়োজনীয় Android অনুমতি দিন।",
        actionHintBanglish = "Status dekhte Permissions button-e tap korun ebong T.A.R.M.S. app theke Android permission din.",
    ),
    INVALID_INPUT(
        motionState = TelegramBotMotionState.FAILED,
        titleEn = "Invalid or Unclear Input",
        titleBn = "অস্পষ্ট বা ভুল ইনপুট",
        titleBanglish = "Invalid ba Unclear Input",
        actionHintEn = "Please rephrase clearly as text (for example: 'open youtube' or 'flashlight on').",
        actionHintBn = "অনুগ্রহ করে স্পষ্টভাবে টেক্সটে লিখুন (যেমন: 'open youtube' বা 'flashlight on')।",
        actionHintBanglish = "Doya kore porishkar kore likhun (jemon: 'open youtube' ba 'flashlight on').",
    ),
    EXECUTION_FAILURE(
        motionState = TelegramBotMotionState.FAILED,
        titleEn = "Execution Failed",
        titleBn = "কমান্ড কার্যকর ব্যর্থ",
        titleBanglish = "Execution Failed",
        actionHintEn = "Check Diagnostics and Task Monitor, then retry once the device is ready.",
        actionHintBn = "ডায়াগনস্টিকস ও টাস্ক মনিটর দেখুন এবং ডিভাইস প্রস্তুত হলে আবার চেষ্টা করুন।",
        actionHintBanglish = "Diagnostics o Task Monitor dekhen, tarpor device ready hole abar try korun.",
    ),
    TELEGRAM_API_FAILURE(
        motionState = TelegramBotMotionState.DELIVERY_FAILED,
        titleEn = "Telegram API Error",
        titleBn = "টেলিগ্রাম API ত্রুটি",
        titleBanglish = "Telegram API Error",
        actionHintEn = "Verify bot connection status in Diagnostics; Telegram temporarily rejected or rate-limited this request.",
        actionHintBn = "ডায়াগনস্টিকসে বটের সংযোগ যাচাই করুন; টেলিগ্রাম সাময়িকভাবে এই অনুরোধটি প্রত্যাখ্যান বা সীমিত করেছে।",
        actionHintBanglish = "Diagnostics-e bot connection check korun; Telegram temporary reject ba rate-limit koreche.",
    ),
    NETWORK_INTERRUPTION(
        motionState = TelegramBotMotionState.RETRYING,
        titleEn = "Network Interrupted",
        titleBn = "নেটওয়ার্ক বিচ্ছিন্ন হয়েছে",
        titleBanglish = "Network Interruption",
        actionHintEn = "Check phone internet access. Pending replies retry automatically without re-running completed actions.",
        actionHintBn = "ফোনের ইন্টারনেট সংযোগ দেখুন। অপেক্ষমাণ রিপ্লাই অ্যাকশন আবার না চালিয়েই স্বয়ংক্রিয়ভাবে পাঠানো হবে।",
        actionHintBanglish = "Phone internet check korun. Pending reply action repeat na korei auto retry hobe.",
    ),
    DELIVERY_PENDING(
        motionState = TelegramBotMotionState.DELIVERY_PENDING,
        titleEn = "Reply Delivery Pending",
        titleBn = "রিপ্লাই পাঠানো অপেক্ষমাণ",
        titleBanglish = "Reply Delivery Pending",
        actionHintEn = "Your action result is saved and queued for retry. Do not repeat sensitive actions unless needed.",
        actionHintBn = "ফলাফলটি সংরক্ষিত আছে এবং পুনরায় পাঠানোর কিউতে রাখা হয়েছে। প্রয়োজন ছাড়া একই অ্যাকশন আবার দেবেন না।",
        actionHintBanglish = "Action result saved ase ebong retry queue-te ache. Dorkar na hole sensitive action repeat korben na.",
    );

    fun title(language: TelegramLanguagePreference): String = when (language) {
        TelegramLanguagePreference.BANGLA -> titleBn
        TelegramLanguagePreference.BANGLISH -> titleBanglish
        else -> titleEn
    }

    fun actionHint(language: TelegramLanguagePreference): String = when (language) {
        TelegramLanguagePreference.BANGLA -> actionHintBn
        TelegramLanguagePreference.BANGLISH -> actionHintBanglish
        else -> actionHintEn
    }
}

