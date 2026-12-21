package com.tarms.app.control

import android.app.admin.DeviceAdminReceiver
import android.content.ComponentName
import android.content.Context

/**
 * Minimal DeviceAdminReceiver declaring only `<force-lock />` so the owner can authorize
 * explicit screen-lock requests without granting wipe or password policies.
 */
class TarmsDeviceAdminReceiver : DeviceAdminReceiver() {
    companion object {
        fun componentName(context: Context): ComponentName =
            ComponentName(context, TarmsDeviceAdminReceiver::class.java)
    }
}
