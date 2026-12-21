package com.tarms.app.presentation.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Official T.A.R.M.S. futuristic cyan and electric-blue palette tokens
 * and custom Material 3 [ColorScheme] definitions.
 */
object TARMSColors {
    // Core Design-System Palette Tokens (preserved for backward compatibility)
    val Background = Color(0xFF070B14)
    val SecondaryBackground = Color(0xFF0D1422)
    val Surface = Color(0xFF121D30)
    val PrimaryAccent = Color(0xFF00D9FF)
    val SecondaryAccent = Color(0xFF557BFF)
    val Success = Color(0xFF29D391)
    val Warning = Color(0xFFFFB547)
    val Error = Color(0xFFFF5577)
    val PrimaryText = Color(0xFFF2F6FF)
    val SecondaryText = Color(0xFF9AAAC3)

    // B21 OMEGA Cosmic Palette Tokens
    val OmegaVoid = Color(0xFF050711)
    val OmegaDeepSpace = Color(0xFF090E1D)
    val OmegaCosmicNavy = Color(0xFF101A32)
    val OmegaElectricCyan = Color(0xFF00E5FF)
    val OmegaQuantumBlue = Color(0xFF477BFF)
    val IntelligenceViolet = Color(0xFF9B5CFF)
    val AuroraMagenta = Color(0xFFE45BFF)
    val OmegaEmerald = Color(0xFF25E6A5)
    val OmegaSolarAmber = Color(0xFFFFBD59)
    val OmegaPlasmaRed = Color(0xFFFF526B)
    val OmegaPureIce = Color(0xFFF4F8FF)
    val OmegaSoftSilver = Color(0xFFAAB7D0)

    // Primary Dark Control-Center Surfaces
    val BackgroundPrimary = Background
    val BackgroundSecondary = SecondaryBackground
    val SurfaceElevated = Surface
    val SurfaceHighlight = Color(0xFF192842)
    val BorderOutline = Color(0xFF233554)
    val BorderSubtle = Color(0xFF19273E)

    // Futuristic Cyan, Quantum Blue & Plasma Violet Brand Accents
    val CyanPrimary = PrimaryAccent
    val CyanMutedContainer = Color(0xFF09364A)
    val SkyGlowTertiary = Color(0xFF7CE8FF)
    val ElectricBlueSecondary = SecondaryAccent
    val CobaltDeepContainer = Color(0xFF1B3A99)

    // Dark Mode Typography Tokens
    val TextPrimary = PrimaryText
    val TextSecondary = SecondaryText

    // Accessible Light Mode Surfaces & Accents
    val LightBackgroundPrimary = Color(0xFFF3F7FC)
    val LightBackgroundSecondary = Color(0xFFE7EFF9)
    val LightSurfaceElevated = Color(0xFFFFFFFF)
    val LightSurfaceHighlight = Color(0xFFF8FBFF)
    val LightBorderOutline = Color(0xFFC7D5E8)
    val LightBorderSubtle = Color(0xFFDDE7F3)
    val LightCyanPrimary = Color(0xFF006B8F)
    val LightElectricBlueSecondary = Color(0xFF2C54D6)
    val LightSuccess = Color(0xFF0B8A5A)
    val LightWarning = Color(0xFFB76E00)
    val LightError = Color(0xFFC92848)
    val LightTextPrimary = Color(0xFF0C1526)
    val LightTextSecondary = Color(0xFF475975)

    val DarkColorScheme: ColorScheme = darkColorScheme(
        primary = PrimaryAccent,
        onPrimary = Background,
        primaryContainer = CyanMutedContainer,
        onPrimaryContainer = SkyGlowTertiary,
        secondary = SecondaryAccent,
        onSecondary = PrimaryText,
        secondaryContainer = CobaltDeepContainer,
        onSecondaryContainer = PrimaryText,
        tertiary = SkyGlowTertiary,
        onTertiary = Background,
        background = Background,
        onBackground = PrimaryText,
        surface = Surface,
        onSurface = PrimaryText,
        surfaceVariant = Surface,
        onSurfaceVariant = SecondaryText,
        surfaceContainerLowest = Background,
        surfaceContainerLow = SecondaryBackground,
        surfaceContainer = Surface,
        surfaceContainerHigh = SurfaceHighlight,
        outline = BorderOutline,
        outlineVariant = BorderSubtle,
        error = Error,
        onError = Background,
        errorContainer = Color(0xFF42111F),
        onErrorContainer = Color(0xFFFFB8C6),
    )

    val ColorScheme: ColorScheme = DarkColorScheme

    val LightColorScheme: ColorScheme = lightColorScheme(
        primary = LightCyanPrimary,
        onPrimary = LightSurfaceElevated,
        primaryContainer = Color(0xFFD6F2FA),
        onPrimaryContainer = Color(0xFF00364B),
        secondary = LightElectricBlueSecondary,
        onSecondary = LightSurfaceElevated,
        secondaryContainer = Color(0xFFDCE5FF),
        onSecondaryContainer = Color(0xFF142D7A),
        tertiary = LightElectricBlueSecondary,
        onTertiary = LightSurfaceElevated,
        background = LightBackgroundPrimary,
        onBackground = LightTextPrimary,
        surface = LightSurfaceElevated,
        onSurface = LightTextPrimary,
        surfaceVariant = LightBackgroundSecondary,
        onSurfaceVariant = LightTextSecondary,
        surfaceContainerLow = LightBackgroundSecondary,
        surfaceContainer = LightSurfaceElevated,
        surfaceContainerHigh = LightSurfaceHighlight,
        outline = LightBorderOutline,
        outlineVariant = LightBorderSubtle,
        error = LightError,
        onError = LightSurfaceElevated,
        errorContainer = Color(0xFFFFE1E7),
        onErrorContainer = Color(0xFF740B24),
    )
}
