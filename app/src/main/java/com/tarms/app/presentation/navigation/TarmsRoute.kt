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
}
