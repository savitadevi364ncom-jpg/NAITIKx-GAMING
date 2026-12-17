package com.naitik.gaming

import android.app.Activity
import android.view.WindowManager

class GamingDisplayTools(private val activity: Activity) {

    fun setBrightness(value: Int) {
        val brightness = value.coerceIn(1, 255) / 255f

        val params = activity.window.attributes
        params.screenBrightness = brightness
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
