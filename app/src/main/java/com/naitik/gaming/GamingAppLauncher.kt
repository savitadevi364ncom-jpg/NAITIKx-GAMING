package com.naitik.gaming

import android.content.Context
import android.content.Intent

class GamingAppLauncher(private val context: Context) {

    fun launchGame(packageName: String): Boolean {
        return try {
            val launchIntent = context.packageManager
                .getLaunchIntentForPackage(packageName)

            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun launchFreeFireMax(): Boolean {
        return launchGame("com.dts.freefiremax")
    }

    fun launchFreeFire(): Boolean {
        return launchGame("com.dts.freefireth")
    }
}
