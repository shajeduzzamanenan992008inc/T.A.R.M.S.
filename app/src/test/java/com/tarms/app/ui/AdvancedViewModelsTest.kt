package com.tarms.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.domain.model.AlertNotificationItem
import com.tarms.app.domain.model.AppSettings
import com.tarms.app.domain.model.DeviceGroupSummary
import com.tarms.app.domain.model.DevicePolicyProfile
import com.tarms.app.domain.model.InstalledAppInfo
import com.tarms.app.domain.model.MaintenanceWindowItem
import com.tarms.app.domain.model.ManagedDeviceItem
import com.tarms.app.domain.model.NetworkDiagnosticResult
import com.tarms.app.domain.model.RemoteCommandItem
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
import com.tarms.app.domain.model.AlertPreferenceItem
import com.tarms.app.domain.model.CommandHistoryPage
import com.tarms.app.domain.model.CommandHistoryQuery
import com.tarms.app.domain.model.TarmsAlertTypes
import com.tarms.app.presentation.screens.alertpreferences.AlertPreferencesViewModel
import com.tarms.app.presentation.screens.commandhistory.CommandHistoryViewModel
import com.tarms.app.security.session.AuthSessionEventBus
import com.tarms.app.domain.repository.AdvancedManagementRepository
import com.tarms.app.domain.repository.SettingsRepository
import com.tarms.app.presentation.screens.appinventory.AppInventoryViewModel
import com.tarms.app.presentation.screens.commands.CommandCenterViewModel
import com.tarms.app.presentation.screens.fleet.FleetDashboardViewModel
import com.tarms.app.presentation.screens.networkdiag.NetworkDiagnosticsViewModel
import com.tarms.app.presentation.screens.security.SecurityCenterViewModel
import com.tarms.app.security.biometric.BiometricGateHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.test.core.app.ApplicationProvider

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AdvancedViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeSettingsRepo : SettingsRepository {
        val flow = MutableStateFlow(AppSettings())
        override val settings: Flow<AppSettings> = flow
        override suspend fun setThemePreference(preference: ThemePreference) {}
        override suspend fun setSessionTimeoutMinutes(minutes: Int) {}
        override suspend fun setTelemetryOptIn(enabled: Boolean) {}
        override suspend fun setOnboardingCompleted(completed: Boolean) {}
        override suspend fun setBackendEndpointUrl(url: String) = AppResult.Success(url)
        override suspend fun setRequireBiometricForSensitiveActions(enabled: Boolean) {
            flow.value = flow.value.copy(requireBiometricForSensitiveActions = enabled)
        }
        override suspend fun setAppInventoryConsentGranted(granted: Boolean) {
            flow.value = flow.value.copy(appInventoryConsentGranted = granted)
        }
    }

    private class FakeAdvancedRepo : AdvancedManagementRepository {
        val devices = mutableListOf(
            ManagedDeviceItem(
                deviceId = "dev_1",
                deviceModel = "Pixel 9",
                androidRelease = "15",
                sdkInt = 35,
                status = "ACTIVE",
                isCurrentDevice = true,
                hasActiveSession = true,
                lastSeenEpochMs = 1_000L,
                stale = false,
            ),
        )
        val groups = mutableListOf<DeviceGroupSummary>()
        val policies = mutableListOf<DevicePolicyProfile>()
        val commands = mutableListOf(
            RemoteCommandItem(
                commandId = "cmd_1",
                deviceId = "dev_1",
                sessionId = "sess_1",
                commandType = "REFRESH_TELEMETRY",
                source = "ANDROID",
                status = "PENDING_APPROVAL",
                requiresApproval = true,
                requiresTotp = false,
                requiresBiometric = false,
                createdAtEpochMs = 1_000L,
                expiresAtEpochMs = 999_000L,
                resultSummary = "",
            ),
        )
        val alerts = mutableListOf(
            AlertNotificationItem("a1", "dev_1", "LOW_BATTERY", "WARNING", "Low Batt", "15%", "OPEN", false, 1_000L),
        )
        val grants = mutableListOf<TimeLimitedGrantItem>()
        val events = mutableListOf(
            SecurityRuleEvent("ev1", "dev_1", "RULE_INVALID_SIG", "HIGH", "Invalid Signature", "Check peer", false, 1_000L),
        )
        val windows = mutableListOf<MaintenanceWindowItem>()
        var totpEnrolled = false
        var totpVerified = false

        override suspend fun fetchFleetDevices(query: String, groupId: String, tag: String, status: String) =
            AppResult.Success(devices.toList())
        override suspend fun uploadTelemetrySample() = AppResult.Success(Unit)
        override suspend fun fetchTelemetryHistory(deviceId: String, limit: Int) = AppResult.Success(emptyList<TelemetrySamplePoint>())
        override suspend fun loadLocalLauncherApps() = AppResult.Success(listOf(InstalledAppInfo("com.tarms.app", "T.A.R.M.S.", "1.0", 1L, false)))
        override suspend fun syncAppInventory(apps: List<InstalledAppInfo>) = AppResult.Success(Unit)
        override suspend fun runAndUploadNetworkDiagnostics(dnsHostname: String) = AppResult.Success(
            NetworkDiagnosticResult("nd1", "WIFI", true, false, dnsHostname, true, 12L, "https://api.tarms.test/v1/health", 200, 18L, 1_000L),
        )
        override suspend fun fetchNetworkDiagnosticsHistory(deviceId: String) = AppResult.Success(emptyList<NetworkDiagnosticResult>())
        override suspend fun fetchGroups() = AppResult.Success(groups.toList())
        override suspend fun createGroup(name: String, description: String): AppResult<DeviceGroupSummary> {
            val g = DeviceGroupSummary("g_${groups.size + 1}", name, description)
            groups += g
            return AppResult.Success(g)
        }
        override suspend fun addDeviceToGroup(groupId: String, deviceId: String) = AppResult.Success(Unit)
        override suspend fun updateDeviceTags(deviceId: String, tags: List<String>) = AppResult.Success(Unit)
        override suspend fun fetchPolicies() = AppResult.Success(policies.toList())
        override suspend fun createPolicy(name: String, requireBiometric: Boolean, requireTotpSensitive: Boolean, maxSessionMinutes: Int, lowBatteryThresholdPct: Int): AppResult<DevicePolicyProfile> {
            val p = DevicePolicyProfile("p1", name, requireBiometric, requireTotpSensitive, maxSessionMinutes, true, true, true, lowBatteryThresholdPct, 180)
            policies += p
            return AppResult.Success(p)
        }
        override suspend fun assignPolicyToDevice(deviceId: String, policyId: String) = AppResult.Success(Unit)
        override suspend fun fetchCommands(deviceId: String, status: String) = AppResult.Success(commands.toList())

        val historyRequests = mutableListOf<CommandHistoryQuery>()
        val alertPreferenceOverrides = mutableMapOf<String, Boolean>()

        override suspend fun fetchCommandHistory(query: CommandHistoryQuery): AppResult<CommandHistoryPage> {
            historyRequests += query
            val filtered = commands.filter {
                (query.commandType.isBlank() || it.commandType == query.commandType) &&
                    (query.status.isBlank() || it.status == query.status)
            }
            val page = filtered.drop(query.offset).take(query.limit)
            return AppResult.Success(
                CommandHistoryPage(
                    commands = page,
                    total = filtered.size,
                    returned = page.size,
                    limit = query.limit,
                    offset = query.offset,
                    hasMore = query.offset + page.size < filtered.size,
                ),
            )
        }

        override suspend fun fetchAlertPreferences(): AppResult<List<AlertPreferenceItem>> = AppResult.Success(
            TarmsAlertTypes.entries.map { descriptor ->
                AlertPreferenceItem(
                    alertType = descriptor.alertType,
                    title = descriptor.title,
                    description = descriptor.description,
                    enabled = alertPreferenceOverrides[descriptor.alertType] ?: true,
                )
            },
        )

        override suspend fun saveAlertPreference(
            alertType: String,
            enabled: Boolean,
            batteryThresholdPct: Int,
            offlineGraceMs: Long,
        ): AppResult<Unit> {
            alertPreferenceOverrides[alertType] = enabled
            return AppResult.Success(Unit)
        }
        override suspend fun enqueueCommand(deviceId: String, sessionId: String, commandType: String, autoAuthorize: Boolean): AppResult<RemoteCommandItem> {
            val c = RemoteCommandItem("cmd_${commands.size + 1}", "dev_1", "sess_1", commandType, "ANDROID", "PENDING_APPROVAL", true, false, false, 1_000L, 90_000L, "")
            commands += c
            return AppResult.Success(c)
        }
        override suspend fun authorizeCommand(commandId: String, approve: Boolean, totpCode: String): AppResult<RemoteCommandItem> {
            val idx = commands.indexOfFirst { it.commandId == commandId }
            val updated = commands[idx].copy(status = if (approve) "QUEUED" else "REJECTED")
            commands[idx] = updated
            return AppResult.Success(updated)
        }
        override suspend fun ackCommand(commandId: String, status: String, resultSummary: String): AppResult<RemoteCommandItem> {
            val idx = commands.indexOfFirst { it.commandId == commandId }
            val updated = commands[idx].copy(status = status, resultSummary = resultSummary)
            commands[idx] = updated
            return AppResult.Success(updated)
        }
        override suspend fun fetchAlerts() = AppResult.Success(alerts.toList())
        override suspend fun acknowledgeAlert(alertId: String): AppResult<Unit> {
            val idx = alerts.indexOfFirst { it.alertId == alertId }
            if (idx >= 0) alerts[idx] = alerts[idx].copy(state = "ACKED")
            return AppResult.Success(Unit)
        }
        override suspend fun saveNotificationThresholds(enabled: Boolean, batteryThresholdPct: Int, offlineGraceSeconds: Int, dailyReportEnabled: Boolean, weeklyReportEnabled: Boolean) = AppResult.Success(Unit)
        override suspend fun fetchSecurityStatus() = AppResult.Success(
            SecurityStatusSummary(totpEnrolled, totpVerified, totpEnrolled && totpVerified, 4, 0L, grants.toList(), events.toList()),
        )
        override suspend fun enrollTotp(): AppResult<TotpEnrollmentResult> {
            totpEnrolled = true
            return AppResult.Success(TotpEnrollmentResult("JBSWY3DPEHPK3PXP", "otpauth://totp/tarms", listOf("AAAA-1111")))
        }
        override suspend fun verifyTotp(code: String): AppResult<Int> {
            totpVerified = true
            return AppResult.Success(4)
        }
        override suspend fun disableTotp(code: String): AppResult<Unit> {
            totpEnrolled = false
            totpVerified = false
            return AppResult.Success(Unit)
        }
        override suspend fun createTimeLimitedGrant(granteeLabel: String, scope: String, durationMinutes: Int, reason: String): AppResult<TimeLimitedGrantItem> {
            val g = TimeLimitedGrantItem("gr_${grants.size + 1}", "dev_1", granteeLabel, scope, 1_000L, 1_800_000L, false, reason)
            grants += g
            return AppResult.Success(g)
        }
        override suspend fun revokeTimeLimitedGrant(grantId: String): AppResult<Unit> {
            val idx = grants.indexOfFirst { it.grantId == grantId }
            if (idx >= 0) grants[idx] = grants[idx].copy(revoked = true)
            return AppResult.Success(Unit)
        }
        override suspend fun acknowledgeSecurityEvent(eventId: String): AppResult<Unit> {
            val idx = events.indexOfFirst { it.eventId == eventId }
            if (idx >= 0) events[idx] = events[idx].copy(acknowledged = true)
            return AppResult.Success(Unit)
        }
        override suspend fun fetchMaintenanceWindows() = AppResult.Success(windows.toList())
        override suspend fun createMaintenanceWindow(name: String, durationMinutes: Int, suppressOffline: Boolean, suppressBattery: Boolean): AppResult<MaintenanceWindowItem> {
            val w = MaintenanceWindowItem("mw_${windows.size + 1}", name, 1_000L, 3_600_000L, suppressOffline, suppressBattery, true)
            windows += w
            return AppResult.Success(w)
        }
        override suspend fun deactivateMaintenanceWindow(windowId: String): AppResult<Unit> {
            val idx = windows.indexOfFirst { it.windowId == windowId }
            if (idx >= 0) windows[idx] = windows[idx].copy(active = false)
            return AppResult.Success(Unit)
        }
        override suspend fun fetchReports() = AppResult.Success(emptyList<SignedDiagnosticReport>())
        override suspend fun generateSignedReport(cadence: String) = AppResult.Failure("NA", "NA")
        override suspend fun verifySignedReport(runId: String) = AppResult.Success(true)
        override suspend fun fetchTimeline(sessionId: String, deviceId: String) = AppResult.Success(emptyList<SessionTimelineItem>())
        override suspend fun fetchWebRtcIceConfig() = AppResult.Success(false to emptyList<WebRtcIceServerConfig>())
        override suspend fun createWebRtcOffer(sessionId: String, consentGranted: Boolean, offerSdp: String) = AppResult.Success(WebRtcSignalingState())
        override suspend fun pollWebRtcSession(webrtcId: String) = AppResult.Success(WebRtcSignalingState())
        override suspend fun postIceCandidate(webrtcId: String, candidateSdp: String) = AppResult.Success(Unit)
        override suspend fun closeWebRtcSession(webrtcId: String, reason: String) = AppResult.Success(Unit)
    }

    @Test
    fun `FleetDashboardViewModel, CommandCenterViewModel, SecurityCenterViewModel, AppInventoryViewModel, and NetworkDiagnosticsViewModel manage state cleanly`() = runTest(testDispatcher) {
        val repo = FakeAdvancedRepo()
        val settingsRepo = FakeSettingsRepo()
        val bioHelper = BiometricGateHelper(ApplicationProvider.getApplicationContext())

        val store = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = when (modelClass) {
                FleetDashboardViewModel::class.java -> FleetDashboardViewModel(repo) as T
                CommandCenterViewModel::class.java -> CommandCenterViewModel(repo, settingsRepo, bioHelper) as T
                SecurityCenterViewModel::class.java -> SecurityCenterViewModel(repo, settingsRepo, bioHelper) as T
                AppInventoryViewModel::class.java -> AppInventoryViewModel(settingsRepo, repo) as T
                NetworkDiagnosticsViewModel::class.java -> NetworkDiagnosticsViewModel(repo) as T
                else -> error("Unexpected $modelClass")
            }
        }

        val fleetVm = ViewModelProvider(store, factory)[FleetDashboardViewModel::class.java]
        val cmdVm = ViewModelProvider(store, factory)[CommandCenterViewModel::class.java]
        val secVm = ViewModelProvider(store, factory)[SecurityCenterViewModel::class.java]
        val appVm = ViewModelProvider(store, factory)[AppInventoryViewModel::class.java]
        val netVm = ViewModelProvider(store, factory)[NetworkDiagnosticsViewModel::class.java]

        val jobs = listOf(
            backgroundScope.launch { cmdVm.uiState.collect() },
            backgroundScope.launch { secVm.uiState.collect() },
            backgroundScope.launch { appVm.uiState.collect() },
        )
        try {
            runCurrent()

            fleetVm.createGroup("Field Ops", "Support fleet")
            runCurrent()
            fleetVm.createPolicy("Strict", true, false, 30, 20)
            runCurrent()
            assertEquals(1, fleetVm.uiState.value.groups.size)
            assertEquals(1, fleetVm.uiState.value.policies.size)

            cmdVm.enqueueAllowlistedCommand("RUN_NETWORK_DIAGNOSTICS")
            runCurrent()
            cmdVm.authorizeCommandWithOptionalBiometric(repo.commands.first(), true, "", null)
            runCurrent()
            cmdVm.acknowledgeAlert("a1")
            runCurrent()
            assertEquals("QUEUED", cmdVm.uiState.value.commands.first().status)
            assertEquals("ACKED", cmdVm.uiState.value.alerts.first().state)

            secVm.enrollTotp()
            runCurrent()
            secVm.verifyTotp("123456")
            runCurrent()
            secVm.createTimeLimitedGrant("Operator", "DIAGNOSTICS_READ_ONLY", 30, "Check")
            runCurrent()
            secVm.createMaintenanceWindow("Patch", 60, true, true)
            runCurrent()
            secVm.acknowledgeSecurityEvent("ev1")
            runCurrent()
            assertTrue(secVm.uiState.value.securityStatus!!.totpEnabled)
            assertEquals(1, secVm.uiState.value.securityStatus!!.activeGrants.size)
            assertEquals(1, secVm.uiState.value.maintenanceWindows.size)
            assertTrue(secVm.uiState.value.securityStatus!!.securityEvents.first().acknowledged)

            appVm.setConsentGranted(true)
            runCurrent()
            assertEquals(1, appVm.uiState.value.apps.size)
            appVm.setConsentGranted(false)
            runCurrent()
            assertTrue(appVm.uiState.value.apps.isEmpty())
            assertFalse(appVm.uiState.value.consentGranted)

            netVm.onHostnameChanged("example.org")
            netVm.runDiagnostics()
            runCurrent()
            assertEquals("example.org", netVm.uiState.value.latestResult?.dnsHostname)
        } finally {
            jobs.forEach { it.cancel() }
            store.clear()
            runCurrent()
        }
    }

    @Test
    fun `CommandHistoryViewModel paginates, filters, and clears sensitive state while AlertPreferencesViewModel persists toggles`() = runTest(testDispatcher) {
        val repo = FakeAdvancedRepo()
        // This test owns the exact command history it pages through.
        repo.commands.clear()
        repeat(30) { index ->
            repo.commands += RemoteCommandItem(
                commandId = "cmd_hist_$index",
                deviceId = "dev_1",
                sessionId = "sess_1",
                commandType = if (index % 2 == 0) "REFRESH_TELEMETRY" else "RUN_NETWORK_DIAGNOSTICS",
                source = "ANDROID",
                status = if (index % 3 == 0) "COMPLETED" else "PENDING",
                requiresApproval = true,
                requiresTotp = false,
                requiresBiometric = false,
                createdAtEpochMs = 1_000L + index,
                expiresAtEpochMs = 999_000L,
                resultSummary = "redacted summary $index",
            )
        }
        val clock = object : TimeProvider {
            override fun nowEpochMs(): Long = 10_000_000L
        }
        val authBus = AuthSessionEventBus(clock)
        val historyVm = CommandHistoryViewModel(repo, clock, authBus)
        val preferencesVm = AlertPreferencesViewModel(repo, authBus)
        val jobs = listOf(
            backgroundScope.launch { historyVm.uiState.collect() },
            backgroundScope.launch { preferencesVm.uiState.collect() },
        )
        try {
            runCurrent()

            // First page only: the ViewModel must not load the whole history.
            assertEquals(CommandHistoryQuery.DEFAULT_PAGE_SIZE, historyVm.uiState.value.commands.size)
            assertTrue(historyVm.uiState.value.hasMore)
            assertEquals(30, historyVm.uiState.value.total)

            historyVm.loadMore()
            runCurrent()
            assertEquals(30, historyVm.uiState.value.commands.size)
            assertFalse(historyVm.uiState.value.hasMore)
            assertEquals(25, repo.historyRequests.last().offset)

            // Status filter is forwarded to the server and resets pagination.
            historyVm.onStatusFilterChange("COMPLETED")
            runCurrent()
            assertEquals("COMPLETED", repo.historyRequests.last().status)
            assertEquals(0, repo.historyRequests.last().offset)
            assertTrue(historyVm.uiState.value.commands.all { it.status == "COMPLETED" })

            // Time-range filter sends a fromEpochMs derived from the injected clock.
            historyVm.onRangeChange(com.tarms.app.presentation.screens.commandhistory.CommandHistoryRange.LAST_24_HOURS)
            runCurrent()
            assertEquals(10_000_000L - 86_400_000L, repo.historyRequests.last().fromEpochMs)

            // Sensitive, server-derived metadata is dropped on logout/revocation.
            historyVm.clearSensitiveState()
            assertTrue(historyVm.uiState.value.commands.isEmpty())
            assertEquals(0, historyVm.uiState.value.total)

            assertEquals(TarmsAlertTypes.entries.size, preferencesVm.uiState.value.items.size)
            preferencesVm.setEnabled(TarmsAlertTypes.LOW_BATTERY, false)
            runCurrent()
            assertEquals(false, repo.alertPreferenceOverrides[TarmsAlertTypes.LOW_BATTERY])
            assertFalse(preferencesVm.uiState.value.items.first { it.alertType == TarmsAlertTypes.LOW_BATTERY }.enabled)

            // Session invalidation must immediately drop both screens' sensitive state.
            assertTrue(authBus.invalidate("Session revoked by owner.", "test"))
            runCurrent()
            assertTrue(historyVm.uiState.value.sessionInvalidated)
            assertTrue(historyVm.uiState.value.commands.isEmpty())
            assertTrue(preferencesVm.uiState.value.sessionInvalidated)
            assertTrue(preferencesVm.uiState.value.items.isEmpty())

            // Duplicate invalidation events are ignored (no duplicate logout).
            assertFalse(authBus.invalidate("Duplicate.", "test"))

            // After re-authentication a fresh load repopulates; nothing stale survives.
            authBus.markAuthenticated("test")
            historyVm.refresh()
            runCurrent()
            assertFalse(historyVm.uiState.value.sessionInvalidated)
            assertTrue(historyVm.uiState.value.commands.isNotEmpty())

            preferencesVm.clearSensitiveState()
            assertTrue(preferencesVm.uiState.value.items.isEmpty())
        } finally {
            jobs.forEach { it.cancel() }
            runCurrent()
        }
    }
}
