package com.tarms.app.core.system

import android.content.Intent
import android.net.Uri
import com.tarms.app.BuildConfig

/**
 * Builds Android's official system package-uninstall confirmation Intent strictly for T.A.R.M.S.
 * Never targets external packages and never obstructs Settings > Apps > Uninstall.
 */
object AppUninstallHelper {

    fun createSelfUninstallIntent(packageName: String): Intent {
        require(packageName == BuildConfig.APPLICATION_ID) {
            "Owner-controlled uninstall targets only ${BuildConfig.APPLICATION_ID}."
        }
        return Intent(Intent.ACTION_DELETE, Uri.fromParts("package", packageName, null))
    }
}
