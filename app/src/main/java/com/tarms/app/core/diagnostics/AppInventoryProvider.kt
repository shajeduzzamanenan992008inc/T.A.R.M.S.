package com.tarms.app.core.diagnostics

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.tarms.app.domain.model.InstalledAppInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

interface AppInventoryProvider {
    suspend fun loadLauncherApps(): List<InstalledAppInfo>
}

/**
 * Play-Policy compliant launcher application inventory using targeted `<queries>`
 * (`ACTION_MAIN` + `CATEGORY_LAUNCHER`) instead of `QUERY_ALL_PACKAGES`.
 */
class AndroidAppInventoryProvider @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : AppInventoryProvider {

    override suspend fun loadLauncherApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val seenPackages = linkedSetOf<String>()
        resolved.mapNotNull { info ->
            val pkgName = info.activityInfo?.packageName ?: return@mapNotNull null
            if (!seenPackages.add(pkgName)) return@mapNotNull null

            val appLabel = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkgName)
            val pkgInfo = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkgName, 0)
                }
            }.getOrNull()
            val versionName = pkgInfo?.versionName.orEmpty().ifBlank { "1.0" }
            val versionCode = if (pkgInfo != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    pkgInfo.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    pkgInfo.versionCode.toLong()
                }
            } else {
                0L
            }
            val appFlags = pkgInfo?.applicationInfo?.flags ?: 0
            val isSystem = (appFlags and ApplicationInfo.FLAG_SYSTEM) != 0

            InstalledAppInfo(
                packageName = pkgName,
                appName = appLabel.ifBlank { pkgName },
                versionName = versionName,
                versionCode = versionCode,
                isSystemApp = isSystem,
            )
        }.sortedBy { it.appName.lowercase() }
    }
}
