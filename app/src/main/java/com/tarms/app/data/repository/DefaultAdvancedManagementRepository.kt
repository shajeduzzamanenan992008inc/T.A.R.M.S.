package com.tarms.app.data.repository

import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.core.diagnostics.AppInventoryProvider
import com.tarms.app.core.diagnostics.DeviceDiagnosticsProvider
import com.tarms.app.core.diagnostics.NetworkDiagnosticsProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.domain.model.AlertNotificationItem
import com.tarms.app.domain.model.AlertPreferenceItem
import com.tarms.app.domain.model.AuditCategory
import com.tarms.app.domain.model.CommandHistoryPage
import com.tarms.app.domain.model.CommandHistoryQuery
import com.tarms.app.domain.model.AuditSeverity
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
import com.tarms.app.domain.model.TarmsAlertTypes
import com.tarms.app.domain.model.TelemetrySamplePoint
import com.tarms.app.domain.model.TimeLimitedGrantItem
import com.tarms.app.domain.model.TotpEnrollmentResult
import com.tarms.app.domain.model.WebRtcIceCandidateRecord
import com.tarms.app.domain.model.WebRtcIceServerConfig
import com.tarms.app.domain.model.WebRtcSignalingState
import com.tarms.app.domain.repository.AdvancedManagementRepository
import com.tarms.app.domain.repository.AuditLogRepository
import com.tarms.app.networking.BackendCallHelper
import com.tarms.app.networking.api.TarmsBackendApi
import com.tarms.app.networking.dto.AckCommandRequestDto
import com.tarms.app.networking.dto.AppInventoryUploadRequestDto
import com.tarms.app.networking.dto.AssignPolicyRequestDto
import com.tarms.app.networking.dto.AuthorizeCommandRequestDto
import com.tarms.app.networking.dto.CreateGrantRequestDto
import com.tarms.app.networking.dto.CreateGroupRequestDto
import com.tarms.app.networking.dto.CreateMaintenanceWindowRequestDto
import com.tarms.app.networking.dto.CreatePolicyRequestDto
import com.tarms.app.networking.dto.DeviceTagsRequestDto
import com.tarms.app.networking.dto.EnqueueCommandRequestDto
import com.tarms.app.networking.dto.GenerateReportRequestDto
import com.tarms.app.networking.dto.GroupMemberRequestDto
import com.tarms.app.networking.dto.InstalledAppDto
import com.tarms.app.networking.dto.NetworkDiagnosticUploadRequestDto
import com.tarms.app.networking.dto.NotificationPrefUpdateRequestDto
import com.tarms.app.networking.dto.RemoteCommandDto
import com.tarms.app.networking.dto.TelemetrySampleUploadDto
import com.tarms.app.networking.dto.TotpCodeRequestDto
import com.tarms.app.networking.dto.VerifyReportRequestDto
import com.tarms.app.networking.dto.WebRtcCloseRequestDto
import com.tarms.app.networking.dto.WebRtcIceCandidatePayloadDto
import com.tarms.app.networking.dto.WebRtcIceCandidateRequestDto
import com.tarms.app.networking.dto.WebRtcOfferRequestDto
import com.tarms.app.security.session.AuthFailureClassifier
import com.tarms.app.security.session.AuthSessionEventBus
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.validation.ValidationResult
import com.tarms.app.security.vault.DeviceAuthVault
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import retrofit2.Response
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultAdvancedManagementRepository @Inject constructor(
    private val prefs: TarmsPreferencesDataSource,
    private val deviceAuthVault: DeviceAuthVault,
    private val backendApi: TarmsBackendApi,
    private val callHelper: BackendCallHelper,
    private val diagnosticsProvider: DeviceDiagnosticsProvider,
    private val appInventoryProvider: AppInventoryProvider,
    private val networkDiagnosticsProvider: NetworkDiagnosticsProvider,
    private val auditLogRepository: AuditLogRepository,
    private val validator: SecurityValidator,
    private val timeProvider: TimeProvider,
    private val json: Json,
    private val authSessionEventBus: AuthSessionEventBus,
) : AdvancedManagementRepository {

    private suspend fun requireContext(): AppResult<Pair<String, String>> {
        val settings = prefs.settingsFlow.first()
        val baseUrl = settings.backendEndpointUrl.trim().trimEnd('/')
        if (baseUrl.isEmpty() || validator.validateHttpsEndpoint(baseUrl) is ValidationResult.Invalid) {
            return AppResult.Failure("BACKEND_NOT_CONFIGURED", "Configure a valid HTTPS backend endpoint in Settings first.")
        }
        val creds = deviceAuthVault.load()
        val token = creds?.deviceToken?.takeIf { it.isNotBlank() }
            ?: creds?.sessionToken?.takeIf { it.isNotBlank() }
            ?: return AppResult.Failure("DEVICE_NOT_REGISTERED", "Register/pair this device with the HTTPS backend first.")
        return AppResult.Success(baseUrl to token)
    }

    private suspend fun <T, R> executeAuthCall(
        block: suspend (baseUrl: String, authHeader: String) -> Response<T>,
        mapper: (T) -> R,
    ): AppResult<R> {
        val ctx = requireContext()
        if (ctx is AppResult.Failure) return ctx
        val (baseUrl, token) = (ctx as AppResult.Success).data
        return try {
            val response = callHelper.executeIdempotent {
                block(baseUrl, "Bearer $token")
            }
            if (response.isSuccessful) {
                val body = response.body()
                    ?: return AppResult.Failure("EMPTY_BODY", "Backend returned an empty response.")
                AppResult.Success(mapper(body))
            } else {
                val err = callHelper.parseError(response)
                if (AuthFailureClassifier.isSessionInvalidating(response.code(), err.code)) {
                    authSessionEventBus.invalidate(err.message, source = "advanced_api")
                }
                AppResult.Failure(err.code, err.message)
            }
        } catch (e: Exception) {
            AppResult.Failure("NETWORK_ERROR", e.message ?: "Unable to reach HTTPS backend.", e)
        }
    }

    override suspend fun fetchFleetDevices(
        query: String,
        groupId: String,
        tag: String,
        status: String,
    ): AppResult<List<ManagedDeviceItem>> {
        val params = buildList {
            if (query.isNotBlank()) add("query=${URLEncoder.encode(query, "UTF-8")}")
            if (groupId.isNotBlank()) add("groupId=${URLEncoder.encode(groupId, "UTF-8")}")
            if (tag.isNotBlank()) add("tag=${URLEncoder.encode(tag, "UTF-8")}")
            if (status.isNotBlank()) add("status=${URLEncoder.encode(status, "UTF-8")}")
        }
        val qs = if (params.isEmpty()) "" else "?${params.joinToString("&")}"
        return executeAuthCall(
            block = { baseUrl, auth -> backendApi.getFleetDevices("$baseUrl/v1/devices$qs", auth) },
            mapper = { dto ->
                dto.devices.map { d ->
                    ManagedDeviceItem(
                        deviceId = d.deviceId,
                        deviceModel = d.deviceModel,
                        androidRelease = d.androidRelease,
                        sdkInt = d.sdkInt,
                        status = d.status,
                        isCurrentDevice = d.isCurrentDevice,
                        hasActiveSession = d.hasActiveSession,
                        activeSessionId = d.activeSessionId,
                        lastSeenEpochMs = d.lastSeenEpochMs,
                        stale = d.stale,
                        batteryPercent = d.latestTelemetry?.batteryPercent,
                        ramUsedMb = d.latestTelemetry?.ramUsedMb,
                        ramTotalMb = d.latestTelemetry?.ramTotalMb,
                        networkTransport = d.latestTelemetry?.networkTransport,
                        groupIds = d.groupIds,
                        tags = d.tags,
                        policyId = d.policyId,
                        policyName = d.policyName,
                        openAlertCount = d.openAlertCount,
                    )
                }
            },
        )
    }

    override suspend fun uploadTelemetrySample(): AppResult<Unit> {
        val creds = deviceAuthVault.load()
            ?: return AppResult.Failure("DEVICE_NOT_REGISTERED", "Device identity not registered yet.")
        val snap = diagnosticsProvider.captureSnapshot()
        return executeAuthCall(
            block = { baseUrl, auth ->
                backendApi.uploadTelemetrySample(
                    url = "$baseUrl/v1/telemetry/samples",
                    request = TelemetrySampleUploadDto(
                        deviceId = creds.deviceId,
                        batteryPercent = snap.batteryPercent,
                        batteryHealth = snap.batteryHealth,
                        batteryTemperatureC = snap.batteryTemperatureCelsius,
                        isCharging = snap.isCharging,
                        ramUsedMb = snap.usedRamMb,
                        ramTotalMb = snap.totalRamMb,
                        storageUsedGb = snap.usedStorageGb,
                        storageTotalGb = snap.totalStorageGb,
                        networkTransport = snap.networkTransport.name,
                        networkValidated = snap.isNetworkValidated,
                        networkMetered = snap.isNetworkMetered,
                        uptimeMs = snap.uptimeMs,
                        capturedAtEpochMs = snap.capturedAtEpochMs,
                    ),
                    authorization = auth,
                )
            },
            mapper = { Unit },
        )
    }

    override suspend fun fetchTelemetryHistory(deviceId: String, limit: Int): AppResult<List<TelemetrySamplePoint>> {
        val creds = deviceAuthVault.load()
        val target = deviceId.ifBlank { creds?.deviceId.orEmpty() }
        return executeAuthCall(
            block = { baseUrl, auth ->
                backendApi.getTelemetryHistory("$baseUrl/v1/telemetry/history?deviceId=${URLEncoder.encode(target, "UTF-8")}&limit=$limit", auth)
            },
            mapper = { dto ->
                dto.samples.map { s ->
                    TelemetrySamplePoint(
                        sampleId = s.sampleId,
                        batteryPercent = s.batteryPercent,
                        batteryHealth = s.batteryHealth,
                        batteryTemperatureC = s.batteryTemperatureC,
                        isCharging = s.isCharging,
                        ramUsedMb = s.ramUsedMb,
                        ramTotalMb = s.ramTotalMb,
                        storageUsedGb = s.storageUsedGb,
                        storageTotalGb = s.storageTotalGb,
                        networkTransport = s.networkTransport,
                        uptimeMs = s.uptimeMs,
                        capturedAtEpochMs = s.capturedAtEpochMs,
                    )
                }
            },
        )
    }

    override suspend fun loadLocalLauncherApps(): AppResult<List<InstalledAppInfo>> {
        val settings = prefs.settingsFlow.first()
        if (!settings.appInventoryConsentGranted) {
            return AppResult.Failure("CONSENT_REQUIRED", "Enable consented launcher app inventory sharing first.")
        }
        return try {
            AppResult.Success(appInventoryProvider.loadLauncherApps())
        } catch (e: Exception) {
            AppResult.Failure("APP_INVENTORY_ERROR", e.message ?: "Unable to read launcher apps.", e)
        }
    }

    override suspend fun syncAppInventory(apps: List<InstalledAppInfo>): AppResult<Unit> {
        val settings = prefs.settingsFlow.first()
        if (!settings.appInventoryConsentGranted) {
            return AppResult.Failure("CONSENT_REQUIRED", "Owner consent is required before syncing app inventory.")
        }
        val creds = deviceAuthVault.load()
            ?: return AppResult.Failure("DEVICE_NOT_REGISTERED", "Register device with backend before syncing inventory.")
        val now = timeProvider.nowEpochMs()
        return executeAuthCall(
            block = { baseUrl, auth ->
                backendApi.uploadAppInventory(
                    url = "$baseUrl/v1/devices/${creds.deviceId}/app-inventory",
                    request = AppInventoryUploadRequestDto(
                        consentGranted = true,
                        capturedAtEpochMs = now,
                        apps = apps.map {
                            InstalledAppDto(
                                packageName = it.packageName,
                                appName = it.appName,
                                versionName = it.versionName,
                                versionCode = it.versionCode,
                                isSystemApp = it.isSystemApp,
                            )
                        },
                    ),
                    authorization = auth,
                )
            },
            mapper = { Unit },
        )
    }

    override suspend fun runAndUploadNetworkDiagnostics(dnsHostname: String): AppResult<NetworkDiagnosticResult> {
        val settings = prefs.settingsFlow.first()
        val localResult = networkDiagnosticsProvider.runDiagnostics(settings.backendEndpointUrl, dnsHostname)
        val creds = deviceAuthVault.load()
        if (creds != null && settings.backendEndpointUrl.trim().startsWith("https://")) {
            executeAuthCall(
                block = { baseUrl, auth ->
                    backendApi.uploadNetworkDiagnostics(
                        url = "$baseUrl/v1/devices/${creds.deviceId}/network-diagnostics",
                        request = NetworkDiagnosticUploadRequestDto(
                            transport = localResult.transport,
                            isValidated = localResult.isValidated,
                            isMetered = localResult.isMetered,
                            dnsHostname = localResult.dnsHostname,
                            dnsResolved = localResult.dnsResolved,
                            dnsLatencyMs = localResult.dnsLatencyMs,
                            httpEndpoint = localResult.httpEndpoint,
                            httpStatusCode = localResult.httpStatusCode,
                            httpLatencyMs = localResult.httpLatencyMs,
                            capturedAtEpochMs = localResult.capturedAtEpochMs,
                        ),
                        authorization = auth,
                    )
                },
                mapper = { Unit },
            )
        }
        return AppResult.Success(localResult)
    }

    override suspend fun fetchNetworkDiagnosticsHistory(deviceId: String): AppResult<List<NetworkDiagnosticResult>> {
        val creds = deviceAuthVault.load()
        val target = deviceId.ifBlank { creds?.deviceId.orEmpty() }
        if (target.isBlank()) return AppResult.Success(emptyList())
        return executeAuthCall(
            block = { baseUrl, auth -> backendApi.getNetworkDiagnostics("$baseUrl/v1/devices/$target/network-diagnostics", auth) },
            mapper = { dto ->
                dto.diagnostics.map { d ->
                    NetworkDiagnosticResult(
                        diagId = d.diagId,
                        transport = d.transport,
                        isValidated = d.isValidated,
                        isMetered = d.isMetered,
                        dnsHostname = d.dnsHostname,
                        dnsResolved = d.dnsResolved,
                        dnsLatencyMs = d.dnsLatencyMs,
                        httpEndpoint = d.httpEndpoint,
                        httpStatusCode = d.httpStatusCode,
                        httpLatencyMs = d.httpLatencyMs,
                        capturedAtEpochMs = d.capturedAtEpochMs,
                    )
                }
            },
        )
    }

    override suspend fun fetchGroups(): AppResult<List<DeviceGroupSummary>> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.getGroups("$baseUrl/v1/groups", auth) },
        mapper = { dto -> dto.groups.map { g -> DeviceGroupSummary(g.groupId, g.name, g.description, g.deviceIds) } },
    )

    override suspend fun createGroup(name: String, description: String): AppResult<DeviceGroupSummary> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.createGroup("$baseUrl/v1/groups", CreateGroupRequestDto(name, description), auth) },
        mapper = { dto -> DeviceGroupSummary(dto.group.groupId, dto.group.name, dto.group.description, dto.group.deviceIds) },
    )

    override suspend fun addDeviceToGroup(groupId: String, deviceId: String): AppResult<Unit> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.addGroupMember("$baseUrl/v1/groups/$groupId/members", GroupMemberRequestDto(deviceId), auth) },
        mapper = { Unit },
    )

    override suspend fun updateDeviceTags(deviceId: String, tags: List<String>): AppResult<Unit> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.setDeviceTags("$baseUrl/v1/devices/$deviceId/tags", DeviceTagsRequestDto(tags), auth) },
        mapper = { Unit },
    )

    override suspend fun fetchPolicies(): AppResult<List<DevicePolicyProfile>> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.getPolicies("$baseUrl/v1/policies", auth) },
        mapper = { dto ->
            dto.policies.map { p ->
                DevicePolicyProfile(
                    p.policyId, p.name, p.requireBiometric, p.requireTotpSensitive, p.maxSessionMinutes,
                    p.allowScreenShare, p.allowDiagnostics, p.allowAppInventory, p.lowBatteryThresholdPct, p.offlineGraceSeconds,
                )
            }
        },
    )

    override suspend fun createPolicy(
        name: String,
        requireBiometric: Boolean,
        requireTotpSensitive: Boolean,
        maxSessionMinutes: Int,
        lowBatteryThresholdPct: Int,
    ): AppResult<DevicePolicyProfile> = executeAuthCall(
        block = { baseUrl, auth ->
            backendApi.createPolicy(
                "$baseUrl/v1/policies",
                CreatePolicyRequestDto(
                    name = name,
                    requireBiometric = requireBiometric,
                    requireTotpSensitive = requireTotpSensitive,
                    maxSessionMinutes = maxSessionMinutes,
                    lowBatteryThresholdPct = lowBatteryThresholdPct,
                ),
                auth,
            )
        },
        mapper = { dto ->
            val p = dto.policy
            DevicePolicyProfile(
                p.policyId, p.name, p.requireBiometric, p.requireTotpSensitive, p.maxSessionMinutes,
                p.allowScreenShare, p.allowDiagnostics, p.allowAppInventory, p.lowBatteryThresholdPct, p.offlineGraceSeconds,
            )
        },
    )

    override suspend fun assignPolicyToDevice(deviceId: String, policyId: String): AppResult<Unit> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.assignPolicy("$baseUrl/v1/devices/$deviceId/policy", AssignPolicyRequestDto(policyId), auth) },
        mapper = { Unit },
    )

    override suspend fun fetchCommands(deviceId: String, status: String): AppResult<List<RemoteCommandItem>> {
        val params = buildList {
            if (deviceId.isNotBlank()) add("deviceId=${URLEncoder.encode(deviceId, "UTF-8")}")
            if (status.isNotBlank()) add("status=${URLEncoder.encode(status, "UTF-8")}")
        }
        val qs = if (params.isEmpty()) "" else "?${params.joinToString("&")}"
        return executeAuthCall(
            block = { baseUrl, auth -> backendApi.getCommands("$baseUrl/v1/commands$qs", auth) },
            mapper = { dto -> dto.commands.map(::mapCommand) },
        )
    }

    override suspend fun fetchCommandHistory(query: CommandHistoryQuery): AppResult<CommandHistoryPage> {
        val params = buildList {
            if (query.deviceId.isNotBlank()) add("deviceId=${URLEncoder.encode(query.deviceId, "UTF-8")}")
            if (query.status.isNotBlank()) add("status=${URLEncoder.encode(query.status, "UTF-8")}")
            if (query.commandType.isNotBlank()) add("commandType=${URLEncoder.encode(query.commandType, "UTF-8")}")
            query.fromEpochMs?.takeIf { it > 0 }?.let { add("fromEpochMs=$it") }
            query.toEpochMs?.takeIf { it > 0 }?.let { add("toEpochMs=$it") }
            add("limit=${query.limit.coerceIn(1, CommandHistoryQuery.MAX_PAGE_SIZE)}")
            add("offset=${query.offset.coerceAtLeast(0)}")
        }
        val qs = params.joinToString("&")
        return executeAuthCall(
            block = { baseUrl, auth -> backendApi.getCommands("$baseUrl/v1/commands?$qs", auth) },
            mapper = { dto ->
                CommandHistoryPage(
                    commands = dto.commands.map(::mapCommand),
                    total = dto.total,
                    returned = dto.returned,
                    limit = if (dto.limit > 0) dto.limit else query.limit,
                    offset = dto.offset,
                    hasMore = dto.hasMore,
                )
            },
        )
    }

    override suspend fun enqueueCommand(
        deviceId: String,
        sessionId: String,
        commandType: String,
        autoAuthorize: Boolean,
    ): AppResult<RemoteCommandItem> {
        val creds = deviceAuthVault.load()
        val targetId = deviceId.ifBlank { creds?.deviceId.orEmpty() }
        return executeAuthCall(
            block = { baseUrl, auth ->
                backendApi.enqueueCommand(
                    "$baseUrl/v1/commands",
                    EnqueueCommandRequestDto(targetId, sessionId.ifBlank { creds?.sessionId.orEmpty() }, commandType, "ANDROID", autoAuthorize),
                    auth,
                )
            },
            mapper = { dto -> mapCommand(dto.command) },
        )
    }

    override suspend fun authorizeCommand(commandId: String, approve: Boolean, totpCode: String): AppResult<RemoteCommandItem> =
        executeAuthCall(
            block = { baseUrl, auth ->
                backendApi.authorizeCommand(
                    "$baseUrl/v1/commands/$commandId/authorize",
                    AuthorizeCommandRequestDto(decision = if (approve) "APPROVE" else "REJECT", totpCode = totpCode),
                    auth,
                )
            },
            mapper = { dto -> mapCommand(dto.command) },
        )

    override suspend fun ackCommand(commandId: String, status: String, resultSummary: String): AppResult<RemoteCommandItem> =
        executeAuthCall(
            block = { baseUrl, auth ->
                backendApi.ackCommand(
                    "$baseUrl/v1/commands/$commandId/ack",
                    AckCommandRequestDto(status = status, resultSummary = resultSummary),
                    auth,
                )
            },
            mapper = { dto -> mapCommand(dto.command) },
        )

    override suspend fun fetchAlerts(): AppResult<List<AlertNotificationItem>> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.getAlerts("$baseUrl/v1/alerts", auth) },
        mapper = { dto ->
            dto.alerts.map { a ->
                AlertNotificationItem(
                    a.alertId, a.deviceId.orEmpty(), a.alertType, a.severity, a.title, a.message, a.state, a.dispatchedTelegram, a.createdAtEpochMs,
                )
            }
        },
    )

    override suspend fun acknowledgeAlert(alertId: String): AppResult<Unit> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.ackAlert("$baseUrl/v1/alerts/$alertId/ack", emptyMap(), auth) },
        mapper = { Unit },
    )

    override suspend fun saveNotificationThresholds(
        enabled: Boolean,
        batteryThresholdPct: Int,
        offlineGraceSeconds: Int,
        dailyReportEnabled: Boolean,
        weeklyReportEnabled: Boolean,
    ): AppResult<Unit> {
        prefs.setAlertThresholdPreferences(batteryThresholdPct, offlineGraceSeconds)
        return executeAuthCall(
            block = { baseUrl, auth ->
                backendApi.updateNotificationPreferences(
                    "$baseUrl/v1/notification-preferences",
                    NotificationPrefUpdateRequestDto(
                        enabled = enabled,
                        batteryThresholdPct = batteryThresholdPct,
                        offlineGraceMs = offlineGraceSeconds * 1000L,
                        dailyReportEnabled = dailyReportEnabled,
                        weeklyReportEnabled = weeklyReportEnabled,
                    ),
                    auth,
                )
            },
            mapper = { Unit },
        )
    }

    override suspend fun fetchAlertPreferences(): AppResult<List<AlertPreferenceItem>> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.getNotificationPreferences("$baseUrl/v1/notification-preferences", auth) },
        mapper = { dto ->
            val ownerWide = dto.preferences.filter { it.deviceId == "*" }
            TarmsAlertTypes.entries.map { descriptor ->
                val pref = ownerWide.firstOrNull { it.alertType == descriptor.alertType }
                AlertPreferenceItem(
                    alertType = descriptor.alertType,
                    title = descriptor.title,
                    description = descriptor.description,
                    enabled = pref?.enabled ?: true,
                    batteryThresholdPct = pref?.batteryThresholdPct ?: 20,
                    offlineGraceMs = pref?.offlineGraceMs ?: 180_000L,
                )
            }
        },
    )

    override suspend fun saveAlertPreference(
        alertType: String,
        enabled: Boolean,
        batteryThresholdPct: Int,
        offlineGraceMs: Long,
    ): AppResult<Unit> = executeAuthCall(
        block = { baseUrl, auth ->
            backendApi.updateNotificationPreferences(
                "$baseUrl/v1/notification-preferences",
                NotificationPrefUpdateRequestDto(
                    alertType = alertType,
                    enabled = enabled,
                    batteryThresholdPct = batteryThresholdPct.coerceIn(5, 90),
                    offlineGraceMs = offlineGraceMs.coerceIn(30_000L, 86_400_000L),
                ),
                auth,
            )
        },
        mapper = { Unit },
    )

    override suspend fun fetchSecurityStatus(): AppResult<SecurityStatusSummary> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.getSecurityStatus("$baseUrl/v1/security/status", auth) },
        mapper = { dto ->
            SecurityStatusSummary(
                totpEnrolled = dto.totpEnrolled,
                totpVerified = dto.totpVerified,
                totpEnabled = dto.totpEnabled,
                remainingBackupCodes = dto.remainingBackupCodes,
                lockedUntilEpochMs = dto.lockedUntilEpochMs,
                activeGrants = dto.activeGrants.map { g ->
                    TimeLimitedGrantItem(g.grantId, g.deviceId, g.granteeLabel, g.scope, g.grantedAtEpochMs, g.expiresAtEpochMs, g.revoked, g.reason)
                },
                securityEvents = dto.securityEvents.map { e ->
                    SecurityRuleEvent(e.eventId, e.deviceId, e.ruleId, e.severity, e.title, e.explanation, e.acknowledged, e.createdAtEpochMs)
                },
            )
        },
    )

    override suspend fun enrollTotp(): AppResult<TotpEnrollmentResult> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.enrollTotp("$baseUrl/v1/security/totp/enroll", emptyMap(), auth) },
        mapper = { dto -> TotpEnrollmentResult(dto.secretBase32, dto.otpauthUri, dto.backupCodes) },
    )

    override suspend fun verifyTotp(code: String): AppResult<Int> {
        val result = executeAuthCall(
            block = { baseUrl, auth -> backendApi.verifyTotp("$baseUrl/v1/security/totp/verify", TotpCodeRequestDto(code), auth) },
            mapper = { dto -> dto.remainingBackupCodes },
        )
        if (result is AppResult.Success) {
            auditLogRepository.append(AuditCategory.SYSTEM, AuditSeverity.INFO, "Owner 2FA Verified", "TOTP factor verified for sensitive actions.")
        }
        return result
    }

    override suspend fun disableTotp(code: String): AppResult<Unit> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.disableTotp("$baseUrl/v1/security/totp/disable", TotpCodeRequestDto(code), auth) },
        mapper = { Unit },
    )

    override suspend fun createTimeLimitedGrant(
        granteeLabel: String,
        scope: String,
        durationMinutes: Int,
        reason: String,
    ): AppResult<TimeLimitedGrantItem> {
        val creds = deviceAuthVault.load()
            ?: return AppResult.Failure("DEVICE_NOT_REGISTERED", "Device registration required.")
        return executeAuthCall(
            block = { baseUrl, auth ->
                backendApi.createTimeLimitedGrant(
                    "$baseUrl/v1/grants",
                    CreateGrantRequestDto(creds.deviceId, granteeLabel, scope, durationMinutes, reason),
                    auth,
                )
            },
            mapper = { dto ->
                val g = dto.grant
                TimeLimitedGrantItem(g.grantId, g.deviceId, g.granteeLabel, g.scope, g.grantedAtEpochMs, g.expiresAtEpochMs, g.revoked, g.reason)
            },
        )
    }

    override suspend fun revokeTimeLimitedGrant(grantId: String): AppResult<Unit> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.revokeTimeLimitedGrant("$baseUrl/v1/grants/$grantId/revoke", emptyMap(), auth) },
        mapper = { Unit },
    )

    override suspend fun acknowledgeSecurityEvent(eventId: String): AppResult<Unit> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.acknowledgeSecurityEvent("$baseUrl/v1/security/events/$eventId/ack", emptyMap(), auth) },
        mapper = { Unit },
    )

    override suspend fun fetchMaintenanceWindows(): AppResult<List<MaintenanceWindowItem>> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.getMaintenanceWindows("$baseUrl/v1/maintenance-windows", auth) },
        mapper = { dto ->
            dto.windows.map { w ->
                MaintenanceWindowItem(w.windowId, w.name, w.startEpochMs, w.endEpochMs, w.suppressOfflineAlerts, w.suppressBatteryAlerts, w.active)
            }
        },
    )

    override suspend fun createMaintenanceWindow(
        name: String,
        durationMinutes: Int,
        suppressOffline: Boolean,
        suppressBattery: Boolean,
    ): AppResult<MaintenanceWindowItem> {
        val now = timeProvider.nowEpochMs()
        return executeAuthCall(
            block = { baseUrl, auth ->
                backendApi.createMaintenanceWindow(
                    "$baseUrl/v1/maintenance-windows",
                    CreateMaintenanceWindowRequestDto(
                        name = name,
                        startEpochMs = now,
                        endEpochMs = now + durationMinutes.coerceIn(5, 1440) * 60_000L,
                        suppressOfflineAlerts = suppressOffline,
                        suppressBatteryAlerts = suppressBattery,
                    ),
                    auth,
                )
            },
            mapper = { dto ->
                val w = dto.window
                MaintenanceWindowItem(w.windowId, w.name, w.startEpochMs, w.endEpochMs, w.suppressOfflineAlerts, w.suppressBatteryAlerts, w.active)
            },
        )
    }

    override suspend fun deactivateMaintenanceWindow(windowId: String): AppResult<Unit> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.deactivateMaintenanceWindow("$baseUrl/v1/maintenance-windows/$windowId", auth) },
        mapper = { Unit },
    )

    override suspend fun fetchReports(): AppResult<List<SignedDiagnosticReport>> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.getReports("$baseUrl/v1/reports", auth) },
        mapper = { dto ->
            dto.reports.map { r ->
                SignedDiagnosticReport(
                    runId = r.runId,
                    cadence = r.cadence,
                    deviceId = r.deviceId,
                    signedDigestHex = r.signedDigestHex,
                    signatureBase64 = r.signatureBase64,
                    createdAtEpochMs = r.createdAtEpochMs,
                    deviceCount = r.summary.deviceCount,
                    activeSessionCount = r.summary.activeSessionCount,
                    openAlertCount = r.summary.openAlertCount,
                    rawJson = json.encodeToString(r),
                )
            }
        },
    )

    override suspend fun generateSignedReport(cadence: String): AppResult<SignedDiagnosticReport> {
        val creds = deviceAuthVault.load()
        return executeAuthCall(
            block = { baseUrl, auth ->
                backendApi.generateReport("$baseUrl/v1/reports/generate", GenerateReportRequestDto(creds?.deviceId.orEmpty(), cadence), auth)
            },
            mapper = { dto ->
                val r = dto.report
                SignedDiagnosticReport(
                    runId = r.runId,
                    cadence = r.cadence,
                    deviceId = r.deviceId,
                    signedDigestHex = r.signedDigestHex,
                    signatureBase64 = r.signatureBase64,
                    createdAtEpochMs = r.createdAtEpochMs,
                    deviceCount = r.summary.deviceCount,
                    activeSessionCount = r.summary.activeSessionCount,
                    openAlertCount = r.summary.openAlertCount,
                    rawJson = json.encodeToString(r),
                )
            },
        )
    }

    override suspend fun verifySignedReport(runId: String): AppResult<Boolean> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.verifyReport("$baseUrl/v1/reports/verify", VerifyReportRequestDto(runId), auth) },
        mapper = { dto -> dto.valid },
    )

    override suspend fun fetchTimeline(sessionId: String, deviceId: String): AppResult<List<SessionTimelineItem>> {
        val creds = deviceAuthVault.load()
        val path = when {
            sessionId.isNotBlank() -> "/v1/sessions/$sessionId/timeline"
            deviceId.isNotBlank() -> "/v1/devices/$deviceId/timeline"
            !creds?.deviceId.isNullOrBlank() -> "/v1/devices/${creds!!.deviceId}/timeline"
            else -> return AppResult.Success(emptyList())
        }
        return executeAuthCall(
            block = { baseUrl, auth -> backendApi.getTimeline("$baseUrl$path", auth) },
            mapper = { dto ->
                dto.events.map { e ->
                    SessionTimelineItem(e.eventId, e.sessionId, e.deviceId, e.eventType, e.actor, e.summary, e.timestampEpochMs)
                }
            },
        )
    }

    override suspend fun fetchWebRtcIceConfig(): AppResult<Pair<Boolean, List<WebRtcIceServerConfig>>> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.getWebRtcIceConfig("$baseUrl/v1/webrtc/ice-config", auth) },
        mapper = { dto ->
            dto.turnConfigured to dto.iceServers.map { WebRtcIceServerConfig(it.urls, it.username, it.credential) }
        },
    )

    override suspend fun createWebRtcOffer(
        sessionId: String,
        consentGranted: Boolean,
        offerSdp: String,
    ): AppResult<WebRtcSignalingState> = executeAuthCall(
        block = { baseUrl, auth ->
            backendApi.createWebRtcOffer("$baseUrl/v1/webrtc/sessions/offer", WebRtcOfferRequestDto(sessionId, consentGranted, offerSdp), auth)
        },
        mapper = { dto ->
            val mappedCandidates = dto.iceCandidates.map {
                WebRtcIceCandidateRecord(
                    candidateId = it.candidateId,
                    senderRole = it.senderRole,
                    sdpMid = it.candidate.sdpMid,
                    sdpMLineIndex = it.candidate.sdpMLineIndex,
                    candidate = it.candidate.candidate,
                    createdAtEpochMs = it.createdAtEpochMs,
                )
            }
            WebRtcSignalingState(
                webrtcId = dto.webrtcSession.webrtcId,
                sessionId = dto.webrtcSession.sessionId,
                state = dto.webrtcSession.state,
                turnConfigured = dto.webrtcSession.turnConfigured,
                iceServers = dto.iceConfig?.iceServers?.map { WebRtcIceServerConfig(it.urls, it.username, it.credential) } ?: emptyList(),
                offerSdp = dto.webrtcSession.offerSdp,
                answerSdp = dto.webrtcSession.answerSdp,
                iceCandidateCount = mappedCandidates.size,
                iceCandidates = mappedCandidates,
                expiresAtEpochMs = dto.webrtcSession.expiresAtEpochMs,
                closedReason = dto.webrtcSession.closedReason,
            )
        },
    )

    override suspend fun pollWebRtcSession(webrtcId: String): AppResult<WebRtcSignalingState> = executeAuthCall(
        block = { baseUrl, auth -> backendApi.getWebRtcSession("$baseUrl/v1/webrtc/sessions/$webrtcId", auth) },
        mapper = { dto ->
            val mappedCandidates = dto.iceCandidates.map {
                WebRtcIceCandidateRecord(
                    candidateId = it.candidateId,
                    senderRole = it.senderRole,
                    sdpMid = it.candidate.sdpMid,
                    sdpMLineIndex = it.candidate.sdpMLineIndex,
                    candidate = it.candidate.candidate,
                    createdAtEpochMs = it.createdAtEpochMs,
                )
            }
            WebRtcSignalingState(
                webrtcId = dto.webrtcSession.webrtcId,
                sessionId = dto.webrtcSession.sessionId,
                state = dto.webrtcSession.state,
                turnConfigured = dto.webrtcSession.turnConfigured,
                iceServers = dto.iceConfig?.iceServers?.map { WebRtcIceServerConfig(it.urls, it.username, it.credential) } ?: emptyList(),
                offerSdp = dto.webrtcSession.offerSdp,
                answerSdp = dto.webrtcSession.answerSdp,
                iceCandidateCount = mappedCandidates.size,
                iceCandidates = mappedCandidates,
                expiresAtEpochMs = dto.webrtcSession.expiresAtEpochMs,
                closedReason = dto.webrtcSession.closedReason,
            )
        },
    )

    override suspend fun postIceCandidate(webrtcId: String, candidateSdp: String): AppResult<Unit> =
        postIceCandidate(webrtcId, candidateSdp, "0", 0)

    override suspend fun postIceCandidate(
        webrtcId: String,
        candidateSdp: String,
        sdpMid: String,
        sdpMLineIndex: Int,
    ): AppResult<Unit> = executeAuthCall(
        block = { baseUrl, auth ->
            backendApi.postWebRtcIceCandidate(
                "$baseUrl/v1/webrtc/sessions/$webrtcId/ice",
                WebRtcIceCandidateRequestDto(
                    senderRole = "DEVICE",
                    candidate = WebRtcIceCandidatePayloadDto(
                        sdpMid = sdpMid,
                        sdpMLineIndex = sdpMLineIndex,
                        candidate = candidateSdp,
                    ),
                ),
                auth,
            )
        },
        mapper = { Unit },
    )

    override suspend fun closeWebRtcSession(webrtcId: String, reason: String): AppResult<Unit> = executeAuthCall(
        block = { baseUrl, auth ->
            backendApi.closeWebRtcSession("$baseUrl/v1/webrtc/sessions/$webrtcId/close", WebRtcCloseRequestDto(reason), auth)
        },
        mapper = { Unit },
    )

    private fun mapCommand(c: RemoteCommandDto): RemoteCommandItem = RemoteCommandItem(
        commandId = c.commandId,
        deviceId = c.deviceId,
        sessionId = c.sessionId,
        commandType = c.commandType,
        source = c.source,
        status = c.status,
        requiresApproval = c.requiresApproval,
        requiresTotp = c.requiresTotp,
        requiresBiometric = c.requiresBiometric,
        createdAtEpochMs = c.createdAtEpochMs,
        expiresAtEpochMs = c.expiresAtEpochMs,
        resultSummary = c.resultSummary,
        completedAtEpochMs = c.executedAtEpochMs,
        expired = c.expired,
        errorCode = c.errorCode,
    )
}
