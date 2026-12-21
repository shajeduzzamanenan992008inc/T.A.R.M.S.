package com.tarms.app.control.controllers

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.tarms.app.control.registry.ActionExecutionResult
import com.tarms.app.control.registry.ActionExecutionStatus
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.core.diagnostics.AppInventoryProvider
import com.tarms.app.domain.model.InstalledAppInfo
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CHECK_APP_INSTALLED
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LIST_INSTALLED_APPS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_APP
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_APP_DETAILS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_APP_PERMISSIONS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_UNINSTALL_APP
import com.tarms.app.intelligence.StructuredCommand
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

interface AppManagementController {
    suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult
}

/**
 * Play-policy compliant Android application controller.
 * Uses targeted launcher `<queries>` via [AppInventoryProvider] (never `QUERY_ALL_PACKAGES`),
 * official system app settings intents, and owner-confirmed `ACTION_DELETE` uninstalls.
 */
@Singleton
class AndroidAppManagementController @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val appInventoryProvider: AppInventoryProvider,
    private val timeProvider: TimeProvider,
) : AppManagementController {

    override suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult {
        val now = timeProvider.nowEpochMs()
        val apps = appInventoryProvider.loadLauncherApps()

        return when (command.actionId) {
            ACTION_LIST_INSTALLED_APPS -> {
                val preview = apps.take(20).joinToString("\n") { "• ${it.appName} (${it.packageName})" }
                val suffix = if (apps.size > 20) "\n… and ${apps.size - 20} more launcher apps." else ""
                ActionExecutionResult(
                    commandId = commandId,
                    actionId = ACTION_LIST_INSTALLED_APPS,
                    status = ActionExecutionStatus.SUCCESS,
                    summary = "Found ${apps.size} launcher-visible apps.\n$preview$suffix",
                    diagnosticsData = mapOf("launcherAppCount" to apps.size.toString()),
                    executedAtEpochMs = now,
                )
            }

            ACTION_CHECK_APP_INSTALLED -> {
                val query = command.parameters["app_query"].orEmpty()
                val match = resolveApp(apps, query)
                if (match != null) {
                    ActionExecutionResult(
                        commandId = commandId,
                        actionId = ACTION_CHECK_APP_INSTALLED,
                        status = ActionExecutionStatus.SUCCESS,
                        summary = "${match.appName} (${match.packageName} v${match.versionName}) is installed.",
                        executedAtEpochMs = now,
                    )
                } else {
                    ActionExecutionResult(
                        commandId = commandId,
                        actionId = ACTION_CHECK_APP_INSTALLED,
                        status = ActionExecutionStatus.SUCCESS,
                        summary = "No launcher-visible app matching '$query' was found on this device.",
                        executedAtEpochMs = now,
                    )
                }
            }

            ACTION_OPEN_APP -> {
                val query = command.parameters["app_query"].orEmpty()
                val match = resolveApp(apps, query)
                    ?: return appNotFoundResult(commandId, ACTION_OPEN_APP, query, now)
                val launchIntent = context.packageManager.getLaunchIntentForPackage(match.packageName)
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ?: return ActionExecutionResult(
                        commandId = commandId,
                        actionId = ACTION_OPEN_APP,
                        status = ActionExecutionStatus.UNSUPPORTED,
                        summary = "${match.appName} (${match.packageName}) has no launchable entry activity.",
                        errorCode = "NO_LAUNCH_INTENT",
                        executedAtEpochMs = now,
                    )
                return runCatching {
                    context.startActivity(launchIntent)
                    ActionExecutionResult(
                        commandId = commandId,
                        actionId = ACTION_OPEN_APP,
                        status = ActionExecutionStatus.SUCCESS,
                        summary = "Launched ${match.appName} (${match.packageName}).",
                        executedAtEpochMs = now,
                    )
                }.getOrElse { e ->
                    ActionExecutionResult(
                        commandId = commandId,
                        actionId = ACTION_OPEN_APP,
                        status = ActionExecutionStatus.FAILED,
                        summary = e.message ?: "Failed to launch ${match.appName}.",
                        errorCode = "APP_LAUNCH_FAILED",
                        executedAtEpochMs = now,
                    )
                }
            }

            ACTION_OPEN_APP_DETAILS -> {
                val query = command.parameters["app_query"].orEmpty()
                val match = resolveApp(apps, query)
                    ?: return appNotFoundResult(commandId, ACTION_OPEN_APP_DETAILS, query, now)
                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", match.packageName, null),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                launchSettingsOrFail(commandId, ACTION_OPEN_APP_DETAILS, intent, "App Info for ${match.appName}", now)
            }

            ACTION_OPEN_APP_PERMISSIONS -> {
                val query = command.parameters["app_query"].orEmpty()
                val match = resolveApp(apps, query)
                    ?: return appNotFoundResult(commandId, ACTION_OPEN_APP_PERMISSIONS, query, now)
                val permIntent = Intent("android.intent.action.MANAGE_APP_PERMISSIONS")
                    .putExtra(Intent.EXTRA_PACKAGE_NAME, match.packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (permIntent.resolveActivity(context.packageManager) != null &&
                    runCatching { context.startActivity(permIntent); true }.getOrDefault(false)
                ) {
                    ActionExecutionResult(
                        commandId = commandId,
                        actionId = ACTION_OPEN_APP_PERMISSIONS,
                        status = ActionExecutionStatus.SUCCESS,
                        summary = "Opened Permission settings for ${match.appName}.",
                        executedAtEpochMs = now,
                    )
                } else {
                    val detailsFallback = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", match.packageName, null),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    launchSettingsOrFail(
                        commandId,
                        ACTION_OPEN_APP_PERMISSIONS,
                        detailsFallback,
                        "App Details (Permissions) for ${match.appName}",
                        now,
                    )
                }
            }

            ACTION_UNINSTALL_APP -> {
                val query = command.parameters["app_query"].orEmpty()
                val match = resolveApp(apps, query)
                    ?: return appNotFoundResult(commandId, ACTION_UNINSTALL_APP, query, now)
                val deleteIntent = Intent(
                    Intent.ACTION_DELETE,
                    Uri.fromParts("package", match.packageName, null),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return if (deleteIntent.resolveActivity(context.packageManager) != null &&
                    runCatching { context.startActivity(deleteIntent); true }.getOrDefault(false)
                ) {
                    ActionExecutionResult(
                        commandId = commandId,
                        actionId = ACTION_UNINSTALL_APP,
                        status = ActionExecutionStatus.NEEDS_USER_ACTION,
                        summary = "Opened Android's official uninstall confirmation dialog for ${match.appName} (${match.packageName}). Owner physical confirmation is required.",
                        errorCode = "OWNER_SYSTEM_DIALOG_OPENED",
                        userActionHint = "Confirm or cancel uninstall in the Android system dialog.",
                        executedAtEpochMs = now,
                    )
                } else {
                    ActionExecutionResult(
                        commandId = commandId,
                        actionId = ACTION_UNINSTALL_APP,
                        status = ActionExecutionStatus.UNSUPPORTED,
                        summary = "System package uninstaller is unavailable for ${match.packageName}.",
                        errorCode = "UNINSTALLER_UNAVAILABLE",
                        executedAtEpochMs = now,
                    )
                }
            }

            else -> ActionExecutionResult(
                commandId = commandId,
                actionId = command.actionId,
                status = ActionExecutionStatus.UNSUPPORTED,
                summary = "Unsupported app action '${command.actionId}'.",
                errorCode = "UNSUPPORTED_ACTION",
                executedAtEpochMs = now,
            )
        }
    }

    private fun resolveApp(apps: List<InstalledAppInfo>, rawQuery: String): InstalledAppInfo? {
        val cleaned = rawQuery.trim().lowercase(Locale.ROOT)
        if (cleaned.isEmpty()) return null
        val normalizedQuery = LOCAL_APP_TRANSLITERATIONS[cleaned] ?: cleaned

        return apps.firstOrNull {
            it.packageName.equals(normalizedQuery, ignoreCase = true) ||
                it.appName.equals(normalizedQuery, ignoreCase = true)
        } ?: apps.firstOrNull {
            it.appName.lowercase(Locale.ROOT).startsWith(normalizedQuery)
        } ?: apps.firstOrNull {
            it.appName.lowercase(Locale.ROOT).contains(normalizedQuery) ||
                it.packageName.lowercase(Locale.ROOT).contains(normalizedQuery)
        }
    }

    private fun appNotFoundResult(
        commandId: String,
        actionId: String,
        query: String,
        now: Long,
    ): ActionExecutionResult = ActionExecutionResult(
        commandId = commandId,
        actionId = actionId,
        status = ActionExecutionStatus.FAILED,
        summary = "App '$query' was not found among launcher-visible apps.",
        errorCode = "APP_NOT_FOUND",
        executedAtEpochMs = now,
    )

    private fun launchSettingsOrFail(
        commandId: String,
        actionId: String,
        intent: Intent,
        label: String,
        now: Long,
    ): ActionExecutionResult {
        if (intent.resolveActivity(context.packageManager) == null) {
            return ActionExecutionResult(
                commandId = commandId,
                actionId = actionId,
                status = ActionExecutionStatus.UNSUPPORTED,
                summary = "$label screen unavailable on this device.",
                errorCode = "ACTIVITY_NOT_FOUND",
                executedAtEpochMs = now,
            )
        }
        return runCatching {
            context.startActivity(intent)
            ActionExecutionResult(
                commandId = commandId,
                actionId = actionId,
                status = ActionExecutionStatus.SUCCESS,
                summary = "Opened $label.",
                executedAtEpochMs = now,
            )
        }.getOrElse { e ->
            ActionExecutionResult(
                commandId = commandId,
                actionId = actionId,
                status = ActionExecutionStatus.FAILED,
                summary = e.message ?: "Unable to open $label.",
                errorCode = "SETTINGS_LAUNCH_FAILED",
                executedAtEpochMs = now,
            )
        }
    }

    private companion object {
        // Local-only Bangla/Banglish app label lookup inside Android Execution Engine (never exposed to AI layer).
        val LOCAL_APP_TRANSLITERATIONS = mapOf(
            "ইউটিউব" to "youtube",
            "ক্রোম" to "chrome",
            "সেটিংস" to "settings",
            "হোয়াটসঅ্যাপ" to "whatsapp",
            "হোয়াটসঅ্যাপ" to "whatsapp",
            "টেলিগ্রাম" to "telegram",
            "ক্যামেরা" to "camera",
            "ক্যালকুলেটর" to "calculator",
            "ক্যালেন্ডার" to "calendar",
            "জিমেইল" to "gmail",
            "ম্যাপস" to "maps",
            "প্লে স্টোর" to "play store",
        )
    }
}
