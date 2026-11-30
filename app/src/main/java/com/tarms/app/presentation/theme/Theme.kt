package com.tarms.app.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tarms.app.domain.model.ThemePreference

@Immutable
data class TarmsExtendedColors(
    val success: Color,
    val warning: Color,
    val navyBackdrop: Color,
    val cyanGlow: Color,
    val electricBlue: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val elevatedSurface: Color,
    val isDark: Boolean,
)

object TarmsSpacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 16.dp
    val lg: Dp = 24.dp
    val xl: Dp = 32.dp
    val screenHorizontal: Dp = 16.dp
    val cardPadding: Dp = 16.dp
    val sectionGap: Dp = 14.dp
}

object TarmsElevation {
    val flat: Dp = 0.dp
    val low: Dp = 1.dp
    val medium: Dp = 4.dp
    val high: Dp = 8.dp
}

val LocalTarmsColors = staticCompositionLocalOf {
    TarmsExtendedColors(
        success = TARMSColors.Success,
        warning = TARMSColors.Warning,
        navyBackdrop = TARMSColors.BackgroundSecondary,
        cyanGlow = TARMSColors.CyanPrimary,
        electricBlue = TARMSColors.ElectricBlueSecondary,
        glassSurface = TARMSColors.SurfaceElevated.copy(alpha = 0.88f),
        glassBorder = TARMSColors.CyanPrimary.copy(alpha = 0.30f),
        elevatedSurface = TARMSColors.SurfaceHighlight,
        isDark = true,
    )
}

@Composable
fun TarmsTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    content: @Composable () -> Unit,
) {
    val isDark = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) TARMSColors.DarkColorScheme else TARMSColors.LightColorScheme
    val extended = if (isDark) {
        TarmsExtendedColors(
            success = TARMSColors.Success,
            warning = TARMSColors.Warning,
            navyBackdrop = TARMSColors.BackgroundSecondary,
            cyanGlow = TARMSColors.CyanPrimary,
            electricBlue = TARMSColors.ElectricBlueSecondary,
            glassSurface = TARMSColors.SurfaceElevated.copy(alpha = 0.88f),
            glassBorder = TARMSColors.CyanPrimary.copy(alpha = 0.30f),
            elevatedSurface = TARMSColors.SurfaceHighlight,
            isDark = true,
        )
    } else {
        TarmsExtendedColors(
            success = TARMSColors.LightSuccess,
            warning = TARMSColors.LightWarning,
            navyBackdrop = TARMSColors.LightBackgroundSecondary,
            cyanGlow = TARMSColors.LightCyanPrimary,
            electricBlue = TARMSColors.LightElectricBlueSecondary,
            glassSurface = TARMSColors.LightSurfaceElevated.copy(alpha = 0.94f),
            glassBorder = TARMSColors.LightCyanPrimary.copy(alpha = 0.28f),
            elevatedSurface = TARMSColors.LightSurfaceHighlight,
            isDark = false,
        )
    }

    CompositionLocalProvider(LocalTarmsColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TarmsTypography,
            shapes = TarmsShapes,
            content = content,
        )
    }
}
