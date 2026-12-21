package com.tarms.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    DARK("Midnight Dark"),
    LIGHT("Daylight Crisp"),
}

@Serializable
enum class TelegramLanguagePreference(val label: String, val code: String) {
    AUTO("Auto (Match Input)", "auto"),
    ENGLISH("English", "en"),
    BANGLA("বাংলা (Bangla)", "bn"),
    BANGLISH("Banglish", "bn-Latn"),
}

@Serializable
enum class TelegramResponseStyle(val label: String) {
    EXECUTIVE("Executive"),
    CONCISE("Concise"),
    TECHNICAL("Technical"),
}

@Serializable
enum class AnimationIntensity(val label: String) {
    FULL("Full"),
    SUBTLE("Subtle"),
    REDUCED("Static / Reduced"),
}

@Serializable
data class AppSettings(
    val themePreference: ThemePreference = ThemePreference.DARK,
    val sessionTimeoutMinutes: Int = 30,
    val telemetryOptIn: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val backendEndpointUrl: String = "",
    val requireBiometricForSensitiveActions: Boolean = false,
    val appInventoryConsentGranted: Boolean = false,
    val periodicTelemetryReportEnabled: Boolean = false,
    val lowBatteryThresholdPct: Int = 20,
    val offlineGraceSeconds: Int = 180,
    val telegramLanguage: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
    val telegramResponseStyle: TelegramResponseStyle = TelegramResponseStyle.EXECUTIVE,
    val animationIntensity: AnimationIntensity = AnimationIntensity.FULL,
    val reducedMotionEnabled: Boolean = false,
    val telegramNotificationsEnabled: Boolean = true,
)
