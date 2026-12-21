package com.tarms.app.presentation.navigation

import kotlinx.serialization.Serializable

sealed interface TarmsRoute {
    @Serializable
    data object Splash : TarmsRoute

    @Serializable
    data object Onboarding : TarmsRoute

    @Serializable
    data object TelegramSetup : TarmsRoute

    @Serializable
    data object Dashboard : TarmsRoute

    @Serializable
    data object Pairing : TarmsRoute

    @Serializable
    data object DeviceInfo : TarmsRoute

    @Serializable
    data object RemoteSession : TarmsRoute

    @Serializable
    data object PermissionsPrivacy : TarmsRoute

    @Serializable
    data object ConnectionStatus : TarmsRoute

    @Serializable
    data object AuditLogs : TarmsRoute

    @Serializable
    data object Settings : TarmsRoute

    @Serializable
    data object About : TarmsRoute

    @Serializable
    data object FleetDashboard : TarmsRoute

    @Serializable
    data object AppInventory : TarmsRoute

    @Serializable
    data object NetworkDiagnostics : TarmsRoute

    @Serializable
    data object CommandCenter : TarmsRoute

    @Serializable
    data object SecurityCenter : TarmsRoute

    @Serializable
    data object CommandHistory : TarmsRoute

    @Serializable
    data object AlertPreferences : TarmsRoute

    @Serializable
    data object CommandIntelligence : TarmsRoute
}
