package com.naitik.gaming

import android.content.Context
import android.provider.Settings

data class TouchInfo(
    val pointerLocationEnabled: Boolean,
    val showTapsEnabled: Boolean
)

class GamingTouchSettings(private val context: Context) {

    fun getTouchInfo(): TouchInfo {
        return TouchInfo(
            pointerLocationEnabled = getSetting("pointer_location"),
            showTapsEnabled = getSetting("show_touches")
        )
    }

    private fun getSetting(name: String): Boolean {
        return try {
            Settings.System.getInt(
                context.contentResolver,
                name,
                0
            ) == 1
        } catch (_: Exception) {
            false
        }
    }

    fun openDeveloperSettings() {
        val intent = android.content.Intent(
            Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
        ).apply {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(intent)
    }
}
