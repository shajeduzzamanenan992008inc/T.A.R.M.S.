package com.tarms.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.tarms.app.domain.model.AlertNotificationItem
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.DeviceGroupSummary
import com.tarms.app.domain.model.DevicePolicyProfile
import com.tarms.app.domain.model.DeviceSnapshot
import com.tarms.app.domain.model.InstalledAppInfo
import com.tarms.app.domain.model.MaintenanceWindowItem
import com.tarms.app.domain.model.ManagedDeviceItem
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.NetworkDiagnosticResult
import com.tarms.app.domain.model.NetworkTransport
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.RemoteCommandItem
import com.tarms.app.domain.model.RemoteSessionState
import com.tarms.app.domain.model.SecurityRuleEvent
import com.tarms.app.domain.model.SecurityStatusSummary
import com.tarms.app.domain.model.SessionTimelineItem
import com.tarms.app.domain.model.SignedDiagnosticReport
import com.tarms.app.domain.model.TelemetrySamplePoint
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.domain.model.TimeLimitedGrantItem
import com.tarms.app.domain.model.TotpEnrollmentResult
import com.tarms.app.domain.model.WebRtcIceServerConfig
import com.tarms.app.domain.model.WebRtcSignalingState
import com.tarms.app.presentation.screens.appinventory.AppInventoryContent
import com.tarms.app.presentation.screens.appinventory.AppInventoryUiState
import com.tarms.app.presentation.screens.commands.CommandCenterContent
import com.tarms.app.presentation.screens.commands.CommandCenterUiState
import com.tarms.app.presentation.screens.deviceinfo.DeviceInfoContent
import com.tarms.app.presentation.screens.deviceinfo.DeviceInfoUiState
import com.tarms.app.presentation.screens.fleet.FleetDashboardContent
import com.tarms.app.presentation.screens.fleet.FleetDashboardUiState
import com.tarms.app.presentation.screens.networkdiag.NetworkDiagnosticsContent
import com.tarms.app.presentation.screens.networkdiag.NetworkDiagnosticsUiState
import com.tarms.app.presentation.screens.security.SecurityCenterContent
import com.tarms.app.presentation.screens.security.SecurityCenterUiState
import com.tarms.app.presentation.screens.session.RemoteSessionContent
import com.tarms.app.presentation.screens.session.RemoteSessionUiState
import com.tarms.app.presentation.theme.TarmsTheme
import com.tarms.app.security.validation.AuthorizationDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class AdvancedScreensRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `FleetDashboardContent renders devices, groups, policies, and triggers filters`() {
        var filterTriggered = false
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                FleetDashboardContent(
                    state = FleetDashboardUiState(
                        devices = listOf(
                            ManagedDeviceItem(
                                deviceId = "dev_fleet_1",
                                deviceModel = "Pixel 9 Pro",
                                androidRelease = "15",
                                sdkInt = 35,
                                status = "ACTIVE",
                                isCurrentDevice = true,
                                hasActiveSession = true,
                                lastSeenEpochMs = 1_760_000_000_000L,
                                stale = false,
                                batteryPercent = 88,
                                tags = listOf("ops", "field"),
                                policyName = "Enterprise",
                                openAlertCount = 1,
                            ),
                        ),
                        groups = listOf(DeviceGroupSummary("g1", "Field Support", "Ops", listOf("dev_fleet_1"))),
                        policies = listOf(DevicePolicyProfile("p1", "Enterprise", true, true, 30, true, true, true, 20, 180)),
                    ),
                    onNavigateBack = {},
                    onSearchChanged = {},
                    onSearchSubmit = { filterTriggered = true },
                    onSelectGroup = {},
                    onSelectStatus = {},
                    onRefreshAll = {},
                    onCreateGroup = { _, _ -> },
                    onAssignDeviceToGroup = { _, _ -> },
                    onUpdateDeviceTags = { _, _ -> },
                    onCreatePolicy = { _, _, _, _, _ -> },
                    onAssignPolicy = { _, _ -> },
                )
            }
        }
        composeRule.onNodeWithTag("fleet_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("fleet_device_dev_fleet_1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("fleet_apply_filter_button").performScrollTo().performClick()
        assertTrue(filterTriggered)
    }

    @Test
    fun `CommandCenterContent renders pending command approvals and alert acknowledgment`() {
        var ackedAlert = ""
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                CommandCenterContent(
                    state = CommandCenterUiState(
                        commands = listOf(
                            RemoteCommandItem("cmd_9", "dev_1", "sess_1", "REFRESH_TELEMETRY", "TELEGRAM", "PENDING_APPROVAL", true, false, false, 1_000L, 90_000L, ""),
                        ),
                        alerts = listOf(
                            AlertNotificationItem("alt_9", "dev_1", "LOW_BATTERY", "WARNING", "Battery Low", "Battery at 15%", "OPEN", true, 1_000L),
                        ),
                    ),
                    onNavigateBack = {},
                    onRefresh = {},
                    onEnqueueCommand = {},
                    onAuthorizeCommand = { _, _, _ -> },
                    onAckCommand = {},
                    onAckAlert = { ackedAlert = it },
                )
            }
        }
        composeRule.onNodeWithTag("command_card_cmd_9").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("alert_ack_alt_9").performScrollTo().performClick()
        assertEquals("alt_9", ackedAlert)
    }

    @Test
    fun `SecurityCenterContent displays 2FA enrollment, biometric switch, grants, events, and maintenance`() {
        var enrolled = false
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                SecurityCenterContent(
                    state = SecurityCenterUiState(
                        securityStatus = SecurityStatusSummary(
                            totpEnrolled = true,
                            totpVerified = true,
                            totpEnabled = true,
                            remainingBackupCodes = 5,
                            lockedUntilEpochMs = 0L,
                            activeGrants = listOf(TimeLimitedGrantItem("g1", "dev_1", "Enan", "DIAGNOSTICS_READ_ONLY", 1_000L, 90_000L, false, "Audit")),
                            securityEvents = listOf(SecurityRuleEvent("e1", "dev_1", "RULE_INVALID_SIG", "HIGH", "Bad Sig", "Details", false, 1_000L)),
                        ),
                        enrollment = TotpEnrollmentResult("JBSWY3DPEHPK3PXP", "otpauth://totp/tarms", listOf("CODE-1111")),
                        maintenanceWindows = listOf(MaintenanceWindowItem("w1", "Nightly Patch", 1_000L, 90_000L, true, true, true)),
                        biometricAvailable = true,
                    ),
                    onNavigateBack = {},
                    onRefresh = {},
                    onSetRequireBiometric = {},
                    onTestBiometric = {},
                    onEnrollTotp = { enrolled = true },
                    onVerifyTotp = {},
                    onDisableTotp = {},
                    onCreateGrant = { _, _, _, _ -> },
                    onRevokeGrant = {},
                    onAckSecurityEvent = {},
                    onCreateMaintenanceWindow = { _, _, _, _ -> },
                    onDeactivateMaintenanceWindow = {},
                )
            }
        }
        composeRule.onNodeWithTag("security_biometric_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("security_enroll_totp_button").performScrollTo().performClick()
        assertTrue(enrolled)
        composeRule.onNodeWithTag("security_maintenance_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Security alerts are NEVER suppressed").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `DeviceInfoContent renders G7 Canvas trend curve and B1 health rows`() {
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                DeviceInfoContent(
                    state = DeviceInfoUiState.Success(
                        snapshot = DeviceSnapshot(
                            manufacturer = "Google",
                            model = "Pixel",
                            androidRelease = "15",
                            sdkInt = 35,
                            securityPatch = "2026-01",
                            primaryAbi = "arm64-v8a",
                            totalRamMb = 8192L,
                            usedRamMb = 3072L,
                            availableRamMb = 5120L,
                            totalStorageGb = 128.0,
                            availableStorageGb = 64.0,
                            batteryPercent = 80,
                            isCharging = false,
                            networkTransport = NetworkTransport.WIFI,
                            capturedAtEpochMs = 1_760_000_000_000L,
                            batteryHealth = "Good",
                            batteryTemperatureCelsius = 30.5,
                            uptimeMs = 120_000L,
                            isNetworkValidated = true,
                            isNetworkMetered = false,
                        ),
                        telemetryHistory = listOf(
                            TelemetrySamplePoint("s1", 82, storageUsedGb = 60.0, storageTotalGb = 128.0, capturedAtEpochMs = 1_000L),
                            TelemetrySamplePoint("s2", 80, storageUsedGb = 64.0, storageTotalGb = 128.0, capturedAtEpochMs = 2_000L),
                        ),
                    ),
                    onNavigateBack = {},
                    onRefresh = {},
                )
            }
        }
        composeRule.onNodeWithTag("device_info_trend_canvas").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("device_info_open_apps_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `AppInventoryContent renders consented launcher app items`() {
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                AppInventoryContent(
                    state = AppInventoryUiState(
                        consentGranted = true,
                        apps = listOf(InstalledAppInfo("com.tarms.app", "T.A.R.M.S.", "1.0", 1L, false)),
                    ),
                    onNavigateBack = {},
                    onToggleConsent = {},
                    onSearchChanged = {},
                    onToggleSystemApps = {},
                    onLoadApps = {},
                    onSyncApps = {},
                )
            }
        }
        composeRule.onNodeWithTag("app_inventory_item_com.tarms.app").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `NetworkDiagnosticsContent renders DNS and HTTPS probe telemetry`() {
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                NetworkDiagnosticsContent(
                    state = NetworkDiagnosticsUiState(
                        latestResult = NetworkDiagnosticResult("nd1", "WIFI", true, false, "api.telegram.org", true, 14L, "https://api.tarms.test/v1/health", 200, 22L, 1_760_000_000_000L),
                    ),
                    onNavigateBack = {},
                    onHostnameChanged = {},
                    onRunDiagnostics = {},
                )
            }
        }
        composeRule.onNodeWithTag("netdiag_latest_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `RemoteSessionContent renders WebRTC signaling, signed reports, and unified timeline cards`() {
        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                RemoteSessionContent(
                    state = RemoteSessionUiState(
                        consent = ConsentRecord(isAccepted = true, acceptedAtEpochMs = 1_000L),
                        pairingState = PairingState.Paired("sess_1", "Enan", 1_000L, 900_000L, setOf(ManagedScope.DIAGNOSTICS_READ_ONLY), "dev_1", "AA:BB"),
                        sessionState = RemoteSessionState(isActive = true, isAuthorizedByServer = true, sessionId = "sess_1"),
                        authorizationDecision = AuthorizationDecision.Authorized,
                        webrtcState = WebRtcSignalingState(
                            webrtcId = "rtc_1",
                            sessionId = "sess_1",
                            state = "OFFERED",
                            turnConfigured = true,
                            iceServers = listOf(WebRtcIceServerConfig(listOf("turn:t.example:3478"))),
                        ),
                        reports = listOf(SignedDiagnosticReport("rep_1", "ON_DEMAND", "dev_1", "deadbeef01234567", "sig", 1_000L, 1, 1, 0, "{}")),
                        timeline = listOf(SessionTimelineItem("tl_1", "sess_1", "dev_1", "SESSION_STARTED", "OWNER", "Started", 1_000L)),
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
        composeRule.onNodeWithTag("session_webrtc_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("session_reports_timeline_card").performScrollTo().assertIsDisplayed()
    }
}
