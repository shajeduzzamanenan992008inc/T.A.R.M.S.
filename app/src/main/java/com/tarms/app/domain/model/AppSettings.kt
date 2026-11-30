package com.tarms.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    DARK("Midnight Dark"),
    LIGHT("Daylight Crisp"),
}

@Serializable
data class AppSettings(
    val themePreference: ThemePreference = ThemePreference.DARK,
    val sessionTimeoutMinutes: Int = 30,
    val telemetryOptIn: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val backendEndpointUrl: String = "",
)
