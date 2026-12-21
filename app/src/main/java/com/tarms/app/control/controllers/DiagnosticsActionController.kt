package com.tarms.app.control.controllers

import com.tarms.app.control.registry.ActionExecutionResult
import com.tarms.app.control.registry.ActionExecutionStatus
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.core.diagnostics.DeviceDiagnosticsProvider
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_BATTERY_STATUS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_DEVICE_IDENTITY
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_DIAGNOSTICS_SUMMARY
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_MEMORY_USAGE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_NETWORK_STATUS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_STORAGE_USAGE
import com.tarms.app.intelligence.StructuredCommand
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

interface DiagnosticsActionController {
    suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult
}

/**
 * Executes read-only local diagnostic queries and builds owner-facing summaries.
 * Output goes strictly to the owner execution channel — NEVER back into the AI translator.
 */
@Singleton
class AndroidDiagnosticsActionController @Inject constructor(
    private val diagnosticsProvider: DeviceDiagnosticsProvider,
    private val timeProvider: TimeProvider,
) : DiagnosticsActionController {

    override suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult {
        val now = timeProvider.nowEpochMs()
        return try {
            val snap = diagnosticsProvider.captureSnapshot()
            when (command.actionId) {
                ACTION_GET_BATTERY_STATUS -> ActionExecutionResult(
                    commandId = commandId,
                    actionId = ACTION_GET_BATTERY_STATUS,
                    status = ActionExecutionStatus.SUCCESS,
                    summary = "Battery: ${snap.batteryPercent}% (${if (snap.isCharging) "Charging" else "Discharging"}), Health: ${snap.batteryHealth}, Temp: ${String.format(Locale.US, "%.1f°C", snap.batteryTemperatureCelsius)}.",
                    diagnosticsData = mapOf(
                        "batteryPercent" to snap.batteryPercent.toString(),
                        "isCharging" to snap.isCharging.toString(),
                    ),
                    executedAtEpochMs = now,
                )

                ACTION_GET_STORAGE_USAGE -> ActionExecutionResult(
                    commandId = commandId,
                    actionId = ACTION_GET_STORAGE_USAGE,
                    status = ActionExecutionStatus.SUCCESS,
                    summary = String.format(
                        Locale.US,
                        "Internal Storage: %.1f GB used / %.1f GB total (%.1f GB free).",
                        snap.usedStorageGb,
                        snap.totalStorageGb,
                        snap.availableStorageGb,
                    ),
                    diagnosticsData = mapOf(
                        "usedStorageGb" to String.format(Locale.US, "%.2f", snap.usedStorageGb),
                        "totalStorageGb" to String.format(Locale.US, "%.2f", snap.totalStorageGb),
                    ),
                    executedAtEpochMs = now,
                )

                ACTION_GET_MEMORY_USAGE -> ActionExecutionResult(
                    commandId = commandId,
                    actionId = ACTION_GET_MEMORY_USAGE,
                    status = ActionExecutionStatus.SUCCESS,
                    summary = "RAM: ${snap.usedRamMb} MB used / ${snap.totalRamMb} MB total (${snap.availableRamMb} MB available).",
                    diagnosticsData = mapOf(
                        "usedRamMb" to snap.usedRamMb.toString(),
                        "totalRamMb" to snap.totalRamMb.toString(),
                    ),
                    executedAtEpochMs = now,
                )

                ACTION_GET_DEVICE_IDENTITY -> ActionExecutionResult(
                    commandId = commandId,
                    actionId = ACTION_GET_DEVICE_IDENTITY,
                    status = ActionExecutionStatus.SUCCESS,
                    summary = "Device: ${snap.manufacturer} ${snap.model}, Android ${snap.androidRelease} (SDK ${snap.sdkInt}), ABI ${snap.primaryAbi}, Security Patch ${snap.securityPatch}.",
                    executedAtEpochMs = now,
                )

                ACTION_GET_NETWORK_STATUS -> ActionExecutionResult(
                    commandId = commandId,
                    actionId = ACTION_GET_NETWORK_STATUS,
                    status = ActionExecutionStatus.SUCCESS,
                    summary = "Network: ${snap.networkTransport.label} (validated=${snap.isNetworkValidated}, metered=${snap.isNetworkMetered}).",
                    executedAtEpochMs = now,
                )

                ACTION_GET_DIAGNOSTICS_SUMMARY -> ActionExecutionResult(
                    commandId = commandId,
                    actionId = ACTION_GET_DIAGNOSTICS_SUMMARY,
                    status = ActionExecutionStatus.SUCCESS,
                    summary = String.format(
                        Locale.US,
                        "%s %s (Android %s) · Battery %d%% · RAM %d/%d MB · Storage %.1f/%.1f GB · Net %s",
                        snap.manufacturer,
                        snap.model,
                        snap.androidRelease,
                        snap.batteryPercent,
                        snap.usedRamMb,
                        snap.totalRamMb,
                        snap.usedStorageGb,
                        snap.totalStorageGb,
                        snap.networkTransport.label,
                    ),
                    executedAtEpochMs = now,
                )

                else -> ActionExecutionResult(
                    commandId = commandId,
                    actionId = command.actionId,
                    status = ActionExecutionStatus.UNSUPPORTED,
                    summary = "Unsupported diagnostic action '${command.actionId}'.",
                    errorCode = "UNSUPPORTED_ACTION",
                    executedAtEpochMs = now,
                )
            }
        } catch (e: Exception) {
            ActionExecutionResult(
                commandId = commandId,
                actionId = command.actionId,
                status = ActionExecutionStatus.FAILED,
                summary = e.message ?: "Unable to capture device diagnostics.",
                errorCode = "DIAGNOSTICS_CAPTURE_FAILED",
                executedAtEpochMs = now,
            )
        }
    }
}
