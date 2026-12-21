package com.tarms.app.presentation.brand

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tarms.app.R
import com.tarms.app.domain.model.AnimationIntensity
import com.tarms.app.presentation.animation.TARMSAnimationEngine
import com.tarms.app.presentation.theme.TARMSColors

/**
 * Reusable B21 gradient token system (subtle, controlled, dark-space cosmic direction).
 */
object TarmsGradients {
    val CosmicHorizon: Brush = Brush.verticalGradient(
        colors = listOf(TARMSColors.OmegaVoid, TARMSColors.OmegaDeepSpace, TARMSColors.OmegaCosmicNavy),
    )
    val QuantumFlow: Brush = Brush.horizontalGradient(
        colors = listOf(TARMSColors.OmegaElectricCyan, TARMSColors.OmegaQuantumBlue),
    )
    val NeuralAurora: Brush = Brush.horizontalGradient(
        colors = listOf(TARMSColors.OmegaElectricCyan, TARMSColors.IntelligenceViolet, TARMSColors.AuroraMagenta),
    )
    val ElectricPulse: Brush = Brush.horizontalGradient(
        colors = listOf(TARMSColors.OmegaElectricCyan, TARMSColors.OmegaEmerald),
    )
    val DeepNebula: Brush = Brush.linearGradient(
        colors = listOf(TARMSColors.OmegaDeepSpace, Color(0xFF161838), TARMSColors.OmegaDeepSpace),
    )
    val SuccessEnergy: Brush = Brush.horizontalGradient(
        colors = listOf(TARMSColors.OmegaEmerald, TARMSColors.OmegaElectricCyan),
    )
    val WarningSpectrum: Brush = Brush.horizontalGradient(
        colors = listOf(TARMSColors.OmegaSolarAmber, TARMSColors.OmegaPlasmaRed),
    )
}

/**
 * 18 canonical visual/animation states across Android UI, Telegram messages, and Mini App (B21).
 * Extends the single existing brand state engine (no competing animation engines).
 */
enum class TarmsVisualState(
    val label: String,
    val telegramBadge: String,
    val accentHex: String,
    val animateWhenEnabled: Boolean,
    val baseDurationMs: Int,
) {
    BOOT_SEQUENCE("Booting", "◐", "#00E5FF", true, TARMSAnimationEngine.SPLASH_REVEAL_MS),
    WELCOME_REVEAL("Welcome", "◈", "#00E5FF", true, 600),
    IDLE_AMBIENT("Ready", "●", "#25E6A5", false, 0),
    COMMAND_RECEIVED("Command Received", "◉", "#00E5FF", true, 220),
    LISTENING("Listening", "◉", "#00E5FF", true, 900),
    VOICE_PROCESSING("Transcribing Voice", "◎", "#477BFF", true, 750),
    AI_THINKING("AI Thinking", "◈", "#9B5CFF", true, 800),
    INTENT_RECOGNITION("Recognizing Intent", "◇", "#9B5CFF", true, 650),
    VALIDATION("Validating Authorization", "◆", "#477BFF", true, 450),
    CONFIRMATION_REQUIRED("Confirmation Needed", "!", "#FFBD59", true, 520),
    TASK_EXECUTION("Executing Action", "▸", "#00E5FF", true, 700),
    TASK_PROGRESS("In Progress", "▸", "#477BFF", true, 650),
    SUCCESS("Completed", "✓", "#25E6A5", false, 220),
    WARNING("Attention Needed", "!", "#FFBD59", false, 260),
    ERROR("Action Failed", "×", "#FF526B", false, 260),
    DISCONNECTED("Disconnected", "○", "#AAB7D0", false, 0),
    RECONNECTING("Reconnecting", "↻", "#FFBD59", true, 1200),
    SHUTDOWN("Shutting Down", "■", "#477BFF", true, TARMSAnimationEngine.SHUTDOWN_INTERACTIVE_MS);

    fun effectiveDurationMs(
        reducedMotion: Boolean,
        intensity: AnimationIntensity = AnimationIntensity.FULL,
    ): Int {
        if (reducedMotion || intensity == AnimationIntensity.REDUCED || !animateWhenEnabled) return 0
        return when (intensity) {
            AnimationIntensity.FULL -> baseDurationMs
            AnimationIntensity.SUBTLE -> (baseDurationMs * 0.6f).toInt().coerceAtLeast(120)
            AnimationIntensity.REDUCED -> 0
        }
    }

    companion object {
        // Backward-compatible B02–B19 state aliases
        val STARTUP: TarmsVisualState = BOOT_SEQUENCE
        val WELCOME: TarmsVisualState = WELCOME_REVEAL
        val IDLE: TarmsVisualState = IDLE_AMBIENT
        val RESPONSE_GENERATION: TarmsVisualState = INTENT_RECOGNITION
        val COMMAND_VALIDATION: TarmsVisualState = VALIDATION
    }
}

/**
 * Single centralized T.A.R.M.S. Brand Identity Engine (B02 + B21).
 */
object TARMSBrandSystem {
    const val OFFICIAL_NAME: String = "T.A.R.M.S."
    const val FULL_NAME: String = "Telegram-based Android Remote Management System"
    const val TAGLINE: String = "Your Intelligent Android Command Platform"
    const val FOUNDER_CREDIT: String = "Founder & Builder: Shajeduzzaman Enan"
    const val BOT_DISPLAY_NAME: String = "T.A.R.M.S."
    const val OFFICIAL_BOT_DESCRIPTION: String =
        "T.A.R.M.S. — Your Intelligent Android Command Platform. Execute authorized Android controls safely via English, Bangla, or Banglish commands. Founder & Builder: Shajeduzzaman Enan."
    const val OFFICIAL_BOT_SHORT_DESCRIPTION: String =
        "Authorized AI-powered Android remote command platform by Shajeduzzaman Enan."

    // Official bundled media references (originals in assets/ remain untouched)
    @DrawableRes val logoEmblemRes: Int = R.drawable.tarms_logo_emblem
    @DrawableRes val logoWordmarkRes: Int = R.drawable.tarms_logo_wordmark
    @DrawableRes val heroBannerRes: Int = R.drawable.tarms_hero_banner
    @RawRes val telegramWelcomePhotoRes: Int = R.raw.tarms_telegram_welcome
    const val WELCOME_PHOTO_FILENAME: String = "tarms-welcome.jpg"
    const val WELCOME_PHOTO_MIME: String = "image/jpeg"
    const val TELEGRAM_MAX_PHOTO_BYTES: Long = 10L * 1024L * 1024L

    // Canonical OMEGA Cosmic semantic tokens
    val Background: Color = TARMSColors.OmegaVoid
    val DeepSpace: Color = TARMSColors.OmegaDeepSpace
    val Surface: Color = TARMSColors.OmegaCosmicNavy
    val ElectricCyan: Color = TARMSColors.OmegaElectricCyan
    val QuantumBlue: Color = TARMSColors.OmegaQuantumBlue
    val RoyalBlue: Color = TARMSColors.OmegaQuantumBlue
    val PlasmaViolet: Color = TARMSColors.IntelligenceViolet
    val AuroraMagenta: Color = TARMSColors.AuroraMagenta
    val PrimaryText: Color = TARMSColors.OmegaPureIce
    val SecondaryText: Color = TARMSColors.OmegaSoftSilver
    val Success: Color = TARMSColors.OmegaEmerald
    val Warning: Color = TARMSColors.OmegaSolarAmber
    val Error: Color = TARMSColors.OmegaPlasmaRed

    // Layout tokens
    val CardCornerRadius: Dp = 18.dp
    val PillCornerRadius: Dp = 999.dp
    val StandardGap: Dp = 12.dp
    val CompactGap: Dp = 8.dp
    val MinTouchTarget: Dp = 48.dp

    // Restrained geometric glyph policy for Telegram chat formatting
    object Symbols {
        const val ONLINE = "◉"
        const val OFFLINE = "○"
        const val SHIELD = "🛡"
        const val AI = "◈"
        const val NODE = "◇"
        const val VOICE = "◌"
        const val CONTROL = "◉"
        const val TASKS = "◇"
        const val STATUS = "▣"
        const val SETTINGS = "⚙"
        const val HELP = "?"
        const val OK = "✓"
        const val WARN = "!"
        const val FAIL = "×"
        const val ARROW = "▸"
        const val DIVIDER = "━━━━━━━━━━━━━━━━━━"
    }

    fun accentColorFor(state: TarmsVisualState): Color = when (state) {
        TarmsVisualState.SUCCESS, TarmsVisualState.IDLE_AMBIENT -> Success
        TarmsVisualState.WARNING,
        TarmsVisualState.RECONNECTING,
        TarmsVisualState.CONFIRMATION_REQUIRED,
        -> Warning
        TarmsVisualState.ERROR -> Error
        TarmsVisualState.DISCONNECTED -> SecondaryText
        TarmsVisualState.AI_THINKING,
        TarmsVisualState.INTENT_RECOGNITION,
        -> PlasmaViolet
        TarmsVisualState.VOICE_PROCESSING,
        TarmsVisualState.VALIDATION,
        TarmsVisualState.TASK_PROGRESS,
        TarmsVisualState.SHUTDOWN,
        -> QuantumBlue
        else -> ElectricCyan
    }

    fun isWelcomePhotoSizeSafe(byteCount: Long): Boolean =
        byteCount in 1L..TELEGRAM_MAX_PHOTO_BYTES

    fun visualStateForLabel(statusName: String): TarmsVisualState = when (statusName.uppercase()) {
        "RECEIVED" -> TarmsVisualState.COMMAND_RECEIVED
        "VALIDATING" -> TarmsVisualState.VALIDATION
        "TRANSLATING" -> TarmsVisualState.AI_THINKING
        "INTENT" -> TarmsVisualState.INTENT_RECOGNITION
        "CONFIRMATION_REQUIRED" -> TarmsVisualState.CONFIRMATION_REQUIRED
        "EXECUTING", "RUNNING" -> TarmsVisualState.TASK_EXECUTION
        "PROGRESS" -> TarmsVisualState.TASK_PROGRESS
        "WAITING_FOR_PERMISSION", "NEEDS_USER_ACTION", "PENDING" -> TarmsVisualState.CONFIRMATION_REQUIRED
        "SUCCESS", "COMPLETED" -> TarmsVisualState.SUCCESS
        "FAILED", "ERROR" -> TarmsVisualState.ERROR
        "UNSUPPORTED", "CANCELLED" -> TarmsVisualState.DISCONNECTED
        else -> TarmsVisualState.IDLE_AMBIENT
    }
}
