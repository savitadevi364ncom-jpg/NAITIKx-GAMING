package com.naitik.gaming

import android.app.Activity
import android.provider.Settings
import android.view.WindowManager

class GamingDisplay(private val activity: Activity) {

    fun getBrightness(): Int {
        return try {
            Settings.System.getInt(
                activity.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS
            )
        } catch (_: Exception) {
            128
        }
    }

    fun setBrightness(value: Int) {
        val params = activity.window.attributes
        params.screenBrightness =
            value.coerceIn(1, 255) / 255f
        activity.window.attributes = params
    }

    fun resetBrightness() {
        val params = activity.window.attributes
        params.screenBrightness =
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        activity.window.attributes = params
    }

    fun keepScreenOn(enabled: Boolean) {
        if (enabled) {
            activity.window.addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        } else {
            activity.window.clearFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }
}
