package com.tarms.app.command

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class PendingPackageActionType {
    INSTALL,
    UNINSTALL,
}

data class PendingPackageRequest(
    val type: PendingPackageActionType,
    val queryOrLabel: String,
    val expectedPackageName: String? = null,
    val requestedAtEpochMs: Long,
)

data class PackageOutcomeEvent(
    val type: PendingPackageActionType,
    val packageName: String,
    val appLabel: String,
    val observedAtEpochMs: Long,
)

/**
 * Observes real Android package add/remove broadcasts so pending Play Store install requests
 * and `ACTION_DELETE` uninstall dialogs are reported as completed ONLY after the OS actually
 * finishes the operation.
 *
 * Uses zero broad storage or package-enumeration permissions: Android only delivers protected
 * `ACTION_PACKAGE_ADDED` / `ACTION_PACKAGE_REMOVED` broadcasts after the user physically confirms
 * installation or uninstallation in Play Store or the system uninstaller.
 */
@Singleton
class PackageInstallOutcomeTracker @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val lock = Any()
    private val pendingRequests = mutableListOf<PendingPackageRequest>()
    private val outcomesFlow = MutableStateFlow<List<PackageOutcomeEvent>>(emptyList())
    val recentOutcomes: StateFlow<List<PackageOutcomeEvent>> = outcomesFlow.asStateFlow()

    @Volatile
    private var receiverRegistered = false

    @Volatile
    private var outcomeListener: ((PackageOutcomeEvent) -> Unit)? = null

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent == null) return
            val pkgName = intent.data?.schemeSpecificPart?.trim().orEmpty()
            if (pkgName.isEmpty()) return
            val isReplacing = intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)
            when (intent.action) {
                Intent.ACTION_PACKAGE_ADDED -> if (!isReplacing) {
                    handleObservedEvent(PendingPackageActionType.INSTALL, pkgName)
                }
                Intent.ACTION_PACKAGE_REMOVED -> if (!isReplacing) {
                    handleObservedEvent(PendingPackageActionType.UNINSTALL, pkgName)
                }
            }
        }
    }

    fun startObserving(onOutcome: ((PackageOutcomeEvent) -> Unit)? = null) {
        if (onOutcome != null) {
            outcomeListener = onOutcome
        }
        synchronized(lock) {
            if (receiverRegistered) return
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addDataScheme("package")
            }
            runCatching {
                ContextCompat.registerReceiver(
                    context,
                    packageReceiver,
                    filter,
                    ContextCompat.RECEIVER_EXPORTED,
                )
                receiverRegistered = true
            }
        }
    }

    fun stopObserving() {
        synchronized(lock) {
            if (!receiverRegistered) return
            runCatching { context.unregisterReceiver(packageReceiver) }
            receiverRegistered = false
            outcomeListener = null
        }
    }

    fun trackPendingInstall(
        queryOrLabel: String,
        expectedPackageName: String? = null,
        nowEpochMs: Long = System.currentTimeMillis(),
    ) {
        val cleanQuery = queryOrLabel.trim()
        if (cleanQuery.isEmpty() && expectedPackageName.isNullOrBlank()) return
        synchronized(lock) {
            pruneExpiredLocked(nowEpochMs)
            pendingRequests.removeAll {
                it.type == PendingPackageActionType.INSTALL &&
                    (
                        (!expectedPackageName.isNullOrBlank() && it.expectedPackageName == expectedPackageName) ||
                            it.queryOrLabel.equals(cleanQuery, ignoreCase = true)
                        )
            }
            pendingRequests += PendingPackageRequest(
                type = PendingPackageActionType.INSTALL,
                queryOrLabel = cleanQuery.ifBlank { expectedPackageName.orEmpty() },
                expectedPackageName = expectedPackageName?.trim()?.takeIf { it.isNotEmpty() },
                requestedAtEpochMs = nowEpochMs,
            )
            trimPendingLocked()
        }
    }

    fun trackPendingUninstall(
        packageName: String,
        appLabel: String,
        nowEpochMs: Long = System.currentTimeMillis(),
    ) {
        val cleanPkg = packageName.trim()
        if (cleanPkg.isEmpty()) return
        synchronized(lock) {
            pruneExpiredLocked(nowEpochMs)
            pendingRequests.removeAll {
                it.type == PendingPackageActionType.UNINSTALL && it.expectedPackageName == cleanPkg
            }
            pendingRequests += PendingPackageRequest(
                type = PendingPackageActionType.UNINSTALL,
                queryOrLabel = appLabel.trim().ifBlank { cleanPkg },
                expectedPackageName = cleanPkg,
                requestedAtEpochMs = nowEpochMs,
            )
            trimPendingLocked()
        }
    }

    fun pendingSnapshot(nowEpochMs: Long = System.currentTimeMillis()): List<PendingPackageRequest> =
        synchronized(lock) {
            pruneExpiredLocked(nowEpochMs)
            pendingRequests.toList()
        }

    internal fun handleObservedEvent(
        type: PendingPackageActionType,
        packageName: String,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): PackageOutcomeEvent? {
        val lowerPkg = packageName.lowercase(Locale.ROOT)
        val matched = synchronized(lock) {
            pruneExpiredLocked(nowEpochMs)
            val idx = pendingRequests.indexOfFirst { req ->
                if (req.type != type) return@indexOfFirst false
                val expected = req.expectedPackageName?.lowercase(Locale.ROOT)
                val query = req.queryOrLabel.lowercase(Locale.ROOT)
                (expected != null && expected == lowerPkg) ||
                    (type == PendingPackageActionType.INSTALL && query.length >= 3 && lowerPkg.contains(query.replace(" ", "")))
            }
            if (idx >= 0) pendingRequests.removeAt(idx) else null
        } ?: return null

        val event = PackageOutcomeEvent(
            type = type,
            packageName = packageName,
            appLabel = matched.queryOrLabel,
            observedAtEpochMs = nowEpochMs,
        )
        outcomesFlow.update { current -> (listOf(event) + current).take(MAX_RECENT_OUTCOMES) }
        outcomeListener?.invoke(event)
        return event
    }

    private fun pruneExpiredLocked(nowEpochMs: Long) {
        pendingRequests.removeAll { nowEpochMs - it.requestedAtEpochMs > PENDING_TTL_MS }
    }

    private fun trimPendingLocked() {
        while (pendingRequests.size > MAX_PENDING_REQUESTS) {
            pendingRequests.removeAt(0)
        }
    }

    private companion object {
        const val PENDING_TTL_MS = 30 * 60 * 1_000L
        const val MAX_PENDING_REQUESTS = 20
        const val MAX_RECENT_OUTCOMES = 20
    }
}
