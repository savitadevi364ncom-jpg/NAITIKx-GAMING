package com.naitik.gaming

import android.content.Context
import android.graphics.Color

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

    // ---------- Vision / aim ----------

    var xrayOn: Boolean
        get() = prefs.getBoolean("xray_on", false)
        set(value) = prefs.edit().putBoolean("xray_on", value).apply()

    var xrayStrength: Int
        get() = prefs.getInt("xray_strength", 65)
        set(value) = prefs.edit().putInt("xray_strength", value).apply()

    var espOn: Boolean
        get() = prefs.getBoolean("esp_on", false)
        set(value) = prefs.edit().putBoolean("esp_on", value).apply()

    var espColor: Int
        get() = prefs.getInt("esp_color", Color.GREEN)
        set(value) = prefs.edit().putInt("esp_color", value).apply()

    var espTolerance: Int
        get() = prefs.getInt("esp_tolerance", 40)
        set(value) = prefs.edit().putInt("esp_tolerance", value).apply()

    var headLockOn: Boolean
        get() = prefs.getBoolean("head_lock_on", false)
        set(value) = prefs.edit().putBoolean("head_lock_on", value).apply()

    var aimIntervalMs: Int
        get() = prefs.getInt("aim_interval_ms", 700)
        set(value) = prefs.edit().putInt("aim_interval_ms", value).apply()

    /** Screen-capture consent token, stored as Intent.toUri(). */
    var captureToken: String?
        get() = prefs.getString("capture_token", null)
        set(value) = prefs.edit().putString("capture_token", value).apply()
}
