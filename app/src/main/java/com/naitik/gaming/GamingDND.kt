
package com.naitik.gaming

import android.content.Context
import android.content.Intent
import android.content.ActivityNotFoundException
import android.app.NotificationManager
import android.provider.Settings

class GamingDND(private val context: Context) {

    fun openDNDSettings() {
        val intent = Intent("android.settings.ZEN_MODE_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            openDNDPermissionSettings()
        }
    }

    fun hasDNDPermission(): Boolean {
        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        return manager.isNotificationPolicyAccessGranted
    }

    fun openDNDPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(intent)
    }
}
