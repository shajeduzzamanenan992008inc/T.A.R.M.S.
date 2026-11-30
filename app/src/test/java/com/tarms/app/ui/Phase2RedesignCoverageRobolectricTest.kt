package com.tarms.app.ui

import android.content.ClipboardManager
import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import com.tarms.app.domain.model.AppSettings
import com.tarms.app.domain.model.AuditCategory
import com.tarms.app.domain.model.AuditLogEntry
import com.tarms.app.domain.model.AuditSeverity
import com.tarms.app.domain.model.ConnectionState
import com.tarms.app.domain.model.ConnectionStatusSnapshot
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.DeviceSnapshot
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.NetworkTransport
import com.tarms.app.domain.model.PairingCode
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.PermissionPolicyItem
import com.tarms.app.domain.model.PermissionState
import com.tarms.app.domain.model.RemoteSessionState
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.presentation.animation.TARMSAnimationEngine
import com.tarms.app.presentation.animation.TarmsShutdownAnimation
import com.tarms.app.presentation.animation.rememberIsLifecycleStarted
import com.tarms.app.presentation.screens.connection.ConnectionStatusContent
import com.tarms.app.presentation.screens.connection.ConnectionUiState
import com.tarms.app.presentation.screens.dashboard.DashboardContent
import com.tarms.app.presentation.screens.dashboard.DashboardUiState
import com.tarms.app.presentation.screens.deviceinfo.DeviceInfoContent
import com.tarms.app.presentation.screens.deviceinfo.DeviceInfoUiState
import com.tarms.app.presentation.screens.logs.AuditLogsContent
import com.tarms.app.presentation.screens.logs.AuditLogsUiState
import com.tarms.app.presentation.screens.onboarding.OnboardingContent
import com.tarms.app.presentation.screens.onboarding.OnboardingUiState
import com.tarms.app.presentation.screens.pairing.PairingContent
import com.tarms.app.presentation.screens.pairing.PairingUiState
import com.tarms.app.presentation.screens.permissions.PermissionsPrivacyContent
import com.tarms.app.presentation.screens.permissions.PermissionsUiState
import com.tarms.app.presentation.screens.session.RemoteSessionContent
import com.tarms.app.presentation.screens.session.RemoteSessionUiState
import com.tarms.app.presentation.screens.settings.SettingsContent
import com.tarms.app.presentation.screens.settings.SettingsUiState
import com.tarms.app.presentation.theme.TarmsTheme
import com.tarms.app.security.consent.ConsentPolicy
import com.tarms.app.security.validation.AuthorizationDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class Phase2RedesignCoverageRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleSnapshot(transport: NetworkTransport = NetworkTransport.WIFI) = DeviceSnapshot(
        manufacturer = "Google",
        model = "Pixel 9 Pro",
        androidRelease = "15",
        sdkInt = 35,
        securityPatch = "2026-01-05",
        primaryAbi = "arm64-v8a",
        totalRamMb = 12_288L,
        usedRamMb = 5_120L,
        availableRamMb = 7_168L,
        totalStorageGb = 256.0,
        availableStorageGb = 192.0,
        batteryPercent = 86,
        isCharging = true,
        networkTransport = transport,
        capturedAtEpochMs = 1_700_000_000_000L,
    )

    @Test
    fun `DashboardContent renders authentic disconnected backend telemetry and device snapshot`() {
        var openedConnection = false
        var openedPairing = false
        var requestedShutdown = false

        val uiState = DashboardUiState(
            consent = ConsentRecord(isAccepted = true, acceptedAtEpochMs = 1_000L),
            pairingState = PairingState.Unpaired,
            sessionState = RemoteSessionState(),
            connection = ConnectionStatusSnapshot(
                backendBaseUrl = "",
                networkTransport = NetworkTransport.WIFI,
                connectionState = ConnectionState.NotConfigured,
            ),
            telegramStatus = TelegramConnectionStatus.Disconnected("No Telegram bot configured"),
            deviceSnapshot = sampleSnapshot(),
            isLoadingDiagnostics = false,
            recentLogs = emptyList(),
        )

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                DashboardContent(
                    state = uiState,
                    onRefreshDiagnostics = {},
                    onEmergencyRevoke = {},
                    onOpenPairing = { openedPairing = true },
                    onOpenSession = {},
                    onOpenDeviceInfo = {},
                    onOpenPermissions = {},
                    onOpenConnection = { openedConnection = true },
                    onOpenAuditLogs = {},
                    onOpenTelegramSetup = {},
                    onRequestShutdown = { requestedShutdown = true },
                )
            }
        }

        composeRule.onNodeWithTag("dashboard_telegram_status_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("BOT DISCONNECTED").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_backend_status_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("PROXY UNSET").assertIsDisplayed()
        composeRule.onNodeWithText("Google Pixel 9 Pro").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_backend_action_button").performScrollTo().performClick()
        assertTrue(openedConnection)
        composeRule.onNodeWithTag("dashboard_pairing_action_button").performScrollTo().performClick()
        assertTrue(openedPairing)
        composeRule.onNodeWithTag("dashboard_shutdown_button").performClick()
        assertTrue(requestedShutdown)
    }

    @Test
    fun `OnboardingContent enforces owner consent gate before enabling continuation`() {
        val policy = ConsentPolicy()
        var uiState by mutableStateOf(
            OnboardingUiState(
                principles = policy.onboardingPrinciples,
                excludedCapabilities = policy.excludedCapabilities,
                consentChecked = false,
            ),
        )
        var submitted = false

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                OnboardingContent(
                    state = uiState,
                    onDiagnosticsChanged = { uiState = uiState.copy(allowDiagnosticsSharing = it) },
                    onNotificationsChanged = { uiState = uiState.copy(allowSessionNotifications = it) },
                    onConsentCheckedChanged = { uiState = uiState.copy(consentChecked = it) },
                    onSubmit = { submitted = true },
                )
            }
        }

        composeRule.onNodeWithTag("onboarding_brand_header").assertIsDisplayed()
        composeRule.onNodeWithText("Explicit Owner Consent").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_continue_button").performScrollTo().assertIsNotEnabled()

        composeRule.onNodeWithTag("onboarding_consent_checkbox_row").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(uiState.consentChecked)

        composeRule.onNodeWithTag("onboarding_continue_button").performScrollTo().assertIsEnabled().performClick()
        assertTrue(submitted)
    }

    @Test
    fun `ConnectionStatusContent renders TarmsArchitectureFlowVisual and error input state`() {
        var checkHealthCalled = false
        val uiState = ConnectionUiState(
            snapshot = ConnectionStatusSnapshot(
                backendBaseUrl = "https://tarms.example.com",
                networkTransport = NetworkTransport.WIFI,
                connectionState = ConnectionState.Connected("tarms.example.com", 32L, 1_700_000_000_000L),
            ),
            endpointInput = "http://bad.example.com",
            feedbackMessage = "Cleartext http:// is rejected.",
            isErrorFeedback = true,
        )

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.LIGHT) {
                ConnectionStatusContent(
                    state = uiState,
                    onNavigateBack = {},
                    onEndpointChanged = {},
                    onSaveEndpoint = {},
                    onCheckHealth = { checkHealthCalled = true },
                )
            }
        }

        composeRule.onNodeWithTag("tarms_architecture_flow_visual").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("HTTPS Backend Base URL").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Cleartext http:// is rejected.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("connection_check_health_button").performScrollTo().performClick()
        assertTrue(checkHealthCalled)
    }

    @Test
    fun `DeviceInfoContent displays loading, error retry, and radar hero success states`() {
        var uiState by mutableStateOf<DeviceInfoUiState>(DeviceInfoUiState.Loading)
        var retryClicks = 0

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                DeviceInfoContent(
                    state = uiState,
                    onNavigateBack = {},
                    onRefresh = { retryClicks++ },
                )
            }
        }

        composeRule.onNodeWithText("Collecting device diagnostics…").assertIsDisplayed()

        uiState = DeviceInfoUiState.Error("Snapshot read failed")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("device_info_retry_button").assertIsDisplayed().performClick()
        assertEquals(1, retryClicks)

        uiState = DeviceInfoUiState.Success(sampleSnapshot())
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("device_info_hero_card").assertIsDisplayed()
        composeRule.onNodeWithText("Memory & Storage").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `AuditLogsContent renders summary banner, security alerts, and empty category state`() {
        var selectedCategory by mutableStateOf<AuditCategory?>(null)
        val entries = listOf(
            AuditLogEntry(
                id = "a1",
                timestampEpochMs = 1_700_000_000_000L,
                category = AuditCategory.PAIRING,
                severity = AuditSeverity.SECURITY_ALERT,
                title = "Pairing Attempts Exhausted",
                detail = "Code invalidated after 3 failed attempts.",
            ),
            AuditLogEntry(
                id = "a2",
                timestampEpochMs = 1_700_000_010_000L,
                category = AuditCategory.CONSENT,
                severity = AuditSeverity.INFO,
                title = "Owner Consent Recorded",
                detail = "Policy v2026.1-phase1 accepted.",
            ),
        )

        composeRule.setContent {
            val filtered = if (selectedCategory == null) entries else entries.filter { it.category == selectedCategory }
            TarmsTheme(themePreference = ThemePreference.DARK) {
                AuditLogsContent(
                    state = AuditLogsUiState(
                        selectedCategory = selectedCategory,
                        allEntriesCount = entries.size,
                        visibleEntries = filtered,
                    ),
                    onNavigateBack = {},
                    onSelectCategory = { selectedCategory = it },
                    onClearNonSecurityLogs = {},
                )
            }
        }

        composeRule.onNodeWithTag("logs_summary_banner").assertIsDisplayed()
        composeRule.onNodeWithText("1 ALERTS").assertIsDisplayed()
        composeRule.onNodeWithText("Pairing Attempts Exhausted").assertIsDisplayed()

        composeRule.onNodeWithTag("logs_filter_session").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("No Matching Audit Entries").assertIsDisplayed()
    }

    @Test
    fun `PermissionsPrivacyContent flattens permission cards and toggles consent button`() {
        var consentAccepted by mutableStateOf(true)
        val sampleItems = listOf(
            PermissionPolicyItem(
                id = "internet",
                title = "HTTPS Network Communication",
                manifestName = android.Manifest.permission.INTERNET,
                rationale = "TLS communication only.",
                state = PermissionState.GRANTED,
                isUserToggleable = false,
            ),
        )

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                PermissionsPrivacyContent(
                    state = PermissionsUiState(
                        consent = ConsentRecord(isAccepted = consentAccepted, acceptedAtEpochMs = 1_000L),
                        permissionItems = sampleItems,
                        excludedCapabilities = listOf("No hidden recording"),
                    ),
                    onNavigateBack = {},
                    onDiagnosticsChanged = {},
                    onSessionNotificationsChanged = {},
                    onRevokeAllConsent = { consentAccepted = false },
                    onGrantOwnerConsent = { consentAccepted = true },
                    onRequestNotifications = {},
                )
            }
        }

        composeRule.onNodeWithTag("permission_item_internet").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("permissions_revoke_consent_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertFalse(consentAccepted)
        composeRule.onNodeWithTag("permissions_accept_consent_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `PairingContent copies code to clipboard and expands TARMSExpandableCard across screens`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pairingState = PairingUiState(
            pairingState = PairingState.CodeGenerated(
                pairingCode = PairingCode("ZXCV-7890", 1_000L, 301_000L, codeId = "c2", maxAttempts = 3),
                attemptsUsed = 0,
                maxAttempts = 3,
                backendInitiated = false,
            ),
            consent = ConsentRecord(isAccepted = true),
            remainingSeconds = 250L,
        )

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                PairingContent(
                    state = pairingState,
                    onNavigateBack = {},
                    onOpenConnection = {},
                    onOpenPermissions = {},
                    onRegisterDevice = {},
                    onRefreshAuthorization = {},
                    onGenerateCode = {},
                    onCodeInputChanged = {},
                    onOperatorHintChanged = {},
                    onVerifyPairing = {},
                    onRevokePairing = {},
                    onRequestUnpair = {},
                    onDismissUnpair = {},
                    onConfirmUnpair = {},
                )
            }
        }

        composeRule.onNodeWithTag("pairing_copy_code_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("ZXCV-7890", clipboard.primaryClip?.getItemAt(0)?.text?.toString())
        composeRule.onNodeWithText("Pairing code copied to clipboard.").assertIsDisplayed()

        composeRule.onNodeWithTag("pairing_protocol_expandable_card").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ECDSA P-256 key", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `RemoteSessionContent expands Session Security Guarantees card`() {
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                RemoteSessionContent(
                    state = RemoteSessionUiState(
                        authorizationDecision = AuthorizationDecision.Denied("NOT_PAIRED", "Pair first"),
                    ),
                    onNavigateBack = {},
                    onOpenPairing = {},
                    onOpenPermissions = {},
                    onToggleScope = {},
                    onStartSession = {},
                    onSendHeartbeat = {},
                    onStopSession = {},
                    onRevokeEverything = {},
                    onApproveDiagnostic = {},
                    onDenyDiagnostic = {},
                )
            }
        }

        composeRule.onNodeWithTag("session_guarantees_expandable_card").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Remote input injection", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w320dp-h568dp-xxhdpi")
    fun `SettingsContent wraps theme and timeout FilterChips cleanly on 320dp compact width`() {
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.SYSTEM) {
                SettingsContent(
                    uiState = SettingsUiState(settings = AppSettings(themePreference = ThemePreference.SYSTEM, sessionTimeoutMinutes = 30)),
                    onNavigateBack = {},
                    onThemeSelected = {},
                    onSessionTimeoutSelected = {},
                    onTelemetryOptInChanged = {},
                    onVerifyTelegram = {},
                    onOpenTelegramSetup = {},
                    onConfirmDisconnectTelegram = {},
                    onOpenPermissions = {},
                    onOpenConnection = {},
                    onOpenAbout = {},
                    onResetConsent = {},
                )
            }
        }

        composeRule.onNodeWithTag("settings_theme_system").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_theme_dark").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_theme_light").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_timeout_60").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `TARMSAnimationEngine enforces responsive interactive timings, 5s cinematic specs, lifecycle pausing, and reduced motion bypass`() {
        assertEquals(900L, TARMSAnimationEngine.SPLASH_HOLD_MS)
        assertEquals(520, TARMSAnimationEngine.SPLASH_REVEAL_MS)
        assertEquals(850, TARMSAnimationEngine.SHUTDOWN_INTERACTIVE_MS)
        assertEquals(5_000, TARMSAnimationEngine.STARTUP_DURATION_MS)
        assertEquals(5_000, TARMSAnimationEngine.SHUTDOWN_DURATION_MS)
        assertEquals(140, TARMSAnimationEngine.BUTTON_PRESS_MS)
        assertEquals(220, TARMSAnimationEngine.STATE_TRANSITION_MS)
        assertEquals(280, TARMSAnimationEngine.NAVIGATION_MS)
        assertEquals(300, TARMSAnimationEngine.CARD_ENTRANCE_MS)
        assertEquals(TARMSAnimationEngine.InstantSpec, TARMSAnimationEngine.shutdownTransitionSpec(reducedMotion = true))
        assertEquals(
            TARMSAnimationEngine.ShutdownTweenSpec,
            TARMSAnimationEngine.shutdownTransitionSpec(reducedMotion = false, durationMs = TARMSAnimationEngine.SHUTDOWN_DURATION_MS),
        )

        val owner = object : LifecycleOwner {
            val registry = LifecycleRegistry(this).apply {
                currentState = Lifecycle.State.STARTED
            }
            override val lifecycle: Lifecycle get() = registry
        }

        var lifecycleStarted by mutableStateOf(false)
        var shutdownCompleted = false
        val context = ApplicationProvider.getApplicationContext<Context>()
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                lifecycleStarted = rememberIsLifecycleStarted()
                TarmsShutdownAnimation(
                    visible = true,
                    onShutdownAnimationFinished = { shutdownCompleted = true },
                )
            }
        }

        composeRule.waitForIdle()
        assertTrue(lifecycleStarted)
        assertTrue(shutdownCompleted)

        composeRule.runOnUiThread {
            owner.registry.currentState = Lifecycle.State.CREATED
        }
        composeRule.waitForIdle()
        assertFalse(lifecycleStarted)

        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }
}
