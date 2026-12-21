package com.tarms.app.presentation.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tarms.app.presentation.ShutdownUiState
import com.tarms.app.presentation.animation.TarmsMotion
import com.tarms.app.presentation.animation.TarmsNavTransitions
import com.tarms.app.presentation.animation.TarmsShutdownAnimation
import com.tarms.app.presentation.animation.rememberReducedMotionEnabled
import com.tarms.app.presentation.components.TARMSBottomNavigation
import com.tarms.app.presentation.components.TARMSNavigationRail
import com.tarms.app.presentation.components.TarmsAnimatedFooter
import com.tarms.app.presentation.components.TarmsFooterHeight
import com.tarms.app.presentation.components.TarmsNavDestination
import com.tarms.app.presentation.screens.about.AboutScreen
import com.tarms.app.presentation.screens.alertpreferences.AlertPreferencesScreen
import com.tarms.app.presentation.screens.appinventory.AppInventoryScreen
import com.tarms.app.presentation.screens.commandhistory.CommandHistoryScreen
import com.tarms.app.presentation.screens.commands.CommandCenterScreen
import com.tarms.app.presentation.screens.connection.ConnectionStatusScreen
import com.tarms.app.presentation.screens.dashboard.DashboardScreen
import com.tarms.app.presentation.screens.deviceinfo.DeviceInfoScreen
import com.tarms.app.presentation.screens.fleet.FleetDashboardScreen
import com.tarms.app.presentation.screens.intelligence.CommandIntelligenceScreen
import com.tarms.app.presentation.screens.logs.AuditLogsScreen
import com.tarms.app.presentation.screens.networkdiag.NetworkDiagnosticsScreen
import com.tarms.app.presentation.screens.onboarding.OnboardingScreen
import com.tarms.app.presentation.screens.pairing.PairingScreen
import com.tarms.app.presentation.screens.permissions.PermissionsPrivacyScreen
import com.tarms.app.presentation.screens.security.SecurityCenterScreen
import com.tarms.app.presentation.screens.session.RemoteSessionScreen
import com.tarms.app.presentation.screens.settings.SettingsScreen
import com.tarms.app.presentation.screens.splash.SplashScreen
import com.tarms.app.presentation.screens.telegramsetup.TelegramSetupScreen

private data class TopLevelDestination(
    val route: TarmsRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val TOP_LEVEL_DESTINATIONS = listOf(
    TopLevelDestination(
        route = TarmsRoute.Dashboard,
        label = "Overview",
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_tab_dashboard",
    ),
    TopLevelDestination(
        route = TarmsRoute.RemoteSession,
        label = "Session",
        selectedIcon = Icons.Filled.SupportAgent,
        unselectedIcon = Icons.Outlined.SupportAgent,
        testTag = "nav_tab_session",
    ),
    TopLevelDestination(
        route = TarmsRoute.DeviceInfo,
        label = "Device",
        selectedIcon = Icons.Filled.Devices,
        unselectedIcon = Icons.Outlined.Devices,
        testTag = "nav_tab_device",
    ),
    TopLevelDestination(
        route = TarmsRoute.AuditLogs,
        label = "Logs",
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_tab_logs",
    ),
    TopLevelDestination(
        route = TarmsRoute.Settings,
        label = "Settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_tab_settings",
    ),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TarmsNavHost(
    widthSizeClass: WindowWidthSizeClass,
    startDestination: TarmsRoute = TarmsRoute.Splash,
    shutdownState: ShutdownUiState? = null,
    onRequestShutdown: ((Boolean) -> Unit)? = null,
    onExitApp: () -> Unit = {},
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val reducedMotion = rememberReducedMotionEnabled()
    var fallbackShuttingDown by remember { mutableStateOf(false) }
    val isShuttingDown = shutdownState?.isOverlayVisible ?: fallbackShuttingDown

    fun triggerShutdown() {
        val handler = onRequestShutdown
        if (handler != null) {
            handler(reducedMotion)
        } else {
            fallbackShuttingDown = true
        }
    }

    val isRootExitDestination = currentDestination != null && (
        currentDestination.hasRoute<TarmsRoute.Dashboard>() ||
            currentDestination.hasRoute<TarmsRoute.TelegramSetup>() ||
            currentDestination.hasRoute<TarmsRoute.Onboarding>()
        )

    BackHandler(enabled = isRootExitDestination && !isShuttingDown) {
        triggerShutdown()
    }

    val showChrome = currentDestination != null &&
        !currentDestination.hasRoute<TarmsRoute.Splash>() &&
        !currentDestination.hasRoute<TarmsRoute.Onboarding>() &&
        !currentDestination.hasRoute<TarmsRoute.TelegramSetup>()

    val isExpandedLayout = widthSizeClass != WindowWidthSizeClass.Compact
    val isImeVisible = WindowInsets.isImeVisible

    fun navigateTopLevel(route: TarmsRoute) {
        val hasDashboardEntry = runCatching {
            navController.getBackStackEntry<TarmsRoute.Dashboard>()
        }.isSuccess
        navController.navigate(route) {
            if (hasDashboardEntry) {
                popUpTo<TarmsRoute.Dashboard> {
                    saveState = true
                }
            } else {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navDestinations = TOP_LEVEL_DESTINATIONS.map { dest ->
        TarmsNavDestination(
            label = dest.label,
            selectedIcon = dest.selectedIcon,
            unselectedIcon = dest.unselectedIcon,
            testTag = dest.testTag,
            selected = currentDestination?.hasRoute(dest.route::class) == true,
            onClick = { navigateTopLevel(dest.route) },
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val showFooter = !isImeVisible && maxHeight >= 420.dp

        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .let { mod ->
                        if (showFooter) {
                            mod
                                .consumeWindowInsets(WindowInsets.navigationBars)
                                .consumeWindowInsets(PaddingValues(bottom = TarmsFooterHeight))
                        } else {
                            mod
                        }
                    },
            ) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (showChrome && !isExpandedLayout && !isImeVisible) {
                            TARMSBottomNavigation(
                                destinations = navDestinations,
                                windowInsets = if (showFooter) WindowInsets(0, 0, 0, 0) else WindowInsets.navigationBars,
                            )
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding),
                    ) {
                        if (showChrome && isExpandedLayout) {
                            TARMSNavigationRail(destinations = navDestinations)
                        }

                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = startDestination,
                                modifier = Modifier
                                    .widthIn(max = 860.dp)
                                    .fillMaxSize(),
                                enterTransition = TarmsNavTransitions.enter(reducedMotion),
                                exitTransition = TarmsNavTransitions.exit(reducedMotion),
                                popEnterTransition = TarmsNavTransitions.popEnter(reducedMotion),
                                popExitTransition = TarmsNavTransitions.popExit(reducedMotion),
                            ) {
                                composable<TarmsRoute.Splash> {
                                    SplashScreen(
                                        onNavigateToTelegramSetup = {
                                            navController.navigate(TarmsRoute.TelegramSetup) {
                                                popUpTo<TarmsRoute.Splash> { inclusive = true }
                                            }
                                        },
                                        onNavigateToDashboard = {
                                            navController.navigate(TarmsRoute.Dashboard) {
                                                popUpTo<TarmsRoute.Splash> { inclusive = true }
                                            }
                                        },
                                    )
                                }

                                composable<TarmsRoute.TelegramSetup> {
                                    TelegramSetupScreen(
                                        onConnectedNavigateToDashboard = {
                                            navController.navigate(TarmsRoute.Dashboard) {
                                                popUpTo<TarmsRoute.TelegramSetup> { inclusive = true }
                                            }
                                        },
                                    )
                                }

                                composable<TarmsRoute.Onboarding> {
                                    OnboardingScreen(
                                        onCompleted = {
                                            navController.navigate(TarmsRoute.Dashboard) {
                                                popUpTo<TarmsRoute.Onboarding> { inclusive = true }
                                            }
                                        },
                                    )
                                }

                                composable<TarmsRoute.Dashboard> {
                                    DashboardScreen(
                                        onOpenPairing = { navController.navigate(TarmsRoute.Pairing) },
                                        onOpenSession = { navController.navigate(TarmsRoute.RemoteSession) },
                                        onOpenDeviceInfo = { navController.navigate(TarmsRoute.DeviceInfo) },
                                        onOpenPermissions = { navController.navigate(TarmsRoute.PermissionsPrivacy) },
                                        onOpenConnection = { navController.navigate(TarmsRoute.ConnectionStatus) },
                                        onOpenAuditLogs = { navController.navigate(TarmsRoute.AuditLogs) },
                                        onOpenTelegramSetup = { navController.navigate(TarmsRoute.TelegramSetup) },
                                        onOpenFleetDashboard = { navController.navigate(TarmsRoute.FleetDashboard) },
                                        onOpenCommandCenter = { navController.navigate(TarmsRoute.CommandCenter) },
                                        onOpenSecurityCenter = { navController.navigate(TarmsRoute.SecurityCenter) },
                                        onOpenNetworkDiagnostics = { navController.navigate(TarmsRoute.NetworkDiagnostics) },
                                        onOpenAppInventory = { navController.navigate(TarmsRoute.AppInventory) },
                                        onRequestShutdown = { triggerShutdown() },
                                    )
                                }

                                composable<TarmsRoute.Pairing> {
                                    PairingScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                        onOpenConnection = { navController.navigate(TarmsRoute.ConnectionStatus) },
                                        onOpenPermissions = { navController.navigate(TarmsRoute.PermissionsPrivacy) },
                                    )
                                }

                                composable<TarmsRoute.DeviceInfo> {
                                    DeviceInfoScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                        onOpenAppInventory = { navController.navigate(TarmsRoute.AppInventory) },
                                        onOpenNetworkDiagnostics = { navController.navigate(TarmsRoute.NetworkDiagnostics) },
                                    )
                                }

                                composable<TarmsRoute.RemoteSession> {
                                    RemoteSessionScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                        onOpenPairing = { navController.navigate(TarmsRoute.Pairing) },
                                        onOpenPermissions = { navController.navigate(TarmsRoute.PermissionsPrivacy) },
                                    )
                                }

                                composable<TarmsRoute.PermissionsPrivacy> {
                                    PermissionsPrivacyScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                    )
                                }

                                composable<TarmsRoute.ConnectionStatus> {
                                    ConnectionStatusScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                    )
                                }

                                composable<TarmsRoute.AuditLogs> {
                                    AuditLogsScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                    )
                                }

                                composable<TarmsRoute.Settings> {
                                    SettingsScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                        onOpenPermissions = { navController.navigate(TarmsRoute.PermissionsPrivacy) },
                                        onOpenConnection = { navController.navigate(TarmsRoute.ConnectionStatus) },
                                        onOpenAbout = { navController.navigate(TarmsRoute.About) },
                                        onOpenTelegramSetup = { navController.navigate(TarmsRoute.TelegramSetup) },
                                        onTelegramDisconnected = {
                                            navController.navigate(TarmsRoute.TelegramSetup) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    inclusive = true
                                                }
                                                launchSingleTop = true
                                            }
                                        },
                                            onConsentReset = {
                                                navController.navigate(TarmsRoute.Onboarding) {
                                                    popUpTo(navController.graph.findStartDestination().id) {
                                                        inclusive = true
                                                    }
                                                }
                                            },
                                            onOpenSecurityCenter = { navController.navigate(TarmsRoute.SecurityCenter) },
                                            onOpenCommandHistory = { navController.navigate(TarmsRoute.CommandHistory) },
                                            onOpenAlertPreferences = { navController.navigate(TarmsRoute.AlertPreferences) },
                                        )
                                }

                                composable<TarmsRoute.About> {
                                    AboutScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                    )
                                }

                                composable<TarmsRoute.FleetDashboard> {
                                    FleetDashboardScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                    )
                                }

                                composable<TarmsRoute.AppInventory> {
                                    AppInventoryScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                    )
                                }

                                composable<TarmsRoute.NetworkDiagnostics> {
                                    NetworkDiagnosticsScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                    )
                                }

                                composable<TarmsRoute.CommandCenter> {
                                    CommandCenterScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                        onOpenCommandIntelligence = { navController.navigate(TarmsRoute.CommandIntelligence) },
                                    )
                                }

                                composable<TarmsRoute.SecurityCenter> {
                                    SecurityCenterScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                    )
                                }

                                composable<TarmsRoute.CommandHistory> {
                                    CommandHistoryScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                    )
                                }

                                composable<TarmsRoute.AlertPreferences> {
                                    AlertPreferencesScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                    )
                                }

                                composable<TarmsRoute.CommandIntelligence> {
                                    CommandIntelligenceScreen(
                                        onNavigateBack = { navController.popBackStack() },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showFooter,
                enter = if (reducedMotion) {
                    EnterTransition.None
                } else {
                    fadeIn(tween(TarmsMotion.FAST_MS)) +
                        expandVertically(tween(TarmsMotion.STATE_TRANSITION_MS), expandFrom = Alignment.Bottom)
                },
                exit = if (reducedMotion) {
                    ExitTransition.None
                } else {
                    fadeOut(tween(TarmsMotion.FAST_MS)) +
                        shrinkVertically(tween(TarmsMotion.STATE_TRANSITION_MS), shrinkTowards = Alignment.Bottom)
                },
            ) {
                TarmsAnimatedFooter()
            }
        }

        TarmsShutdownAnimation(
            visible = isShuttingDown,
            statusLabel = shutdownState?.stageLabel ?: "Shutting down T.A.R.M.S. Control Center…",
            externalProgress = shutdownState?.progress,
            onShutdownAnimationFinished = {
                if (shutdownState == null) {
                    onExitApp()
                }
            },
        )
    }
}
