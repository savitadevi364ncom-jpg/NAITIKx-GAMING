package com.naitik.gaming

import android.content.Context

class GamingSettings(context: Context) {

    private val prefs = context.getSharedPreferences(
        "naitikx_gaming_settings",
        Context.MODE_PRIVATE
    )

    var gamingMode: Boolean
        get() = prefs.getBoolean("gaming_mode", false)
        set(value) = prefs.edit().putBoolean("gaming_mode", value).apply()

    var vibrationEnabled: Boolean
        get() = prefs.getBoolean("vibration_enabled", true)
        set(value) = prefs.edit().putBoolean("vibration_enabled", value).apply()

    var soundEnabled: Boolean
        get() = prefs.getBoolean("sound_enabled", true)
        set(value) = prefs.edit().putBoolean("sound_enabled", value).apply()

    var darkTheme: Boolean
        get() = prefs.getBoolean("dark_theme", true)
        set(value) = prefs.edit().putBoolean("dark_theme", value).apply()
}
