package com.naitik.gaming

import android.content.Context

/**
 * Real boost pass: governor -> performance, fixed performance mode, kill background,
 * drop caches, disable animations. Everything is reverted by restore().
 */
class GamingBoost(context: Context) {

    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("naitikx_boost", Context.MODE_PRIVATE)

    private val govPaths = (0..7).map {
        "/sys/devices/system/cpu/cpu$it/cpufreq/scaling_governor"
    }

    fun apply(mode: GamingShell.Mode): Int {
        // Save the current governor once so restore can put it back exactly.
        if (prefs.getString("saved_gov", null) == null) {
            val gov = GamingShell.run(mode, "cat ${govPaths[0]} 2>/dev/null")
            if (!gov.isNullOrBlank()) prefs.edit().putString("saved_gov", gov.trim()).apply()
        }

        val cmds = mutableListOf(
            "settings put global animator_duration_scale 0",
            "settings put global transition_animation_scale 0",
            "settings put global window_animation_scale 0",
            "settings put global low_power 0",
            "cmd power set-fixed-performance-mode-enabled true",
            "cmd deviceidle whitelist +com.dts.freefiremax",
            "cmd deviceidle whitelist +com.mojang.minecraftpe",
            "for f in ${govPaths.joinToString(" ")}; do echo performance > \$f 2>/dev/null; done",
            "am kill-all",
            "sync",
            "echo 3 > /proc/sys/vm/drop_caches"
        )
        val ok = GamingShell.runAll(mode, cmds)
        if (ok > 0) prefs.edit().putBoolean("boost_active", true).apply()
        return ok
    }

    fun restore(mode: GamingShell.Mode): Int {
        val saved = prefs.getString("saved_gov", "schedutil") ?: "schedutil"
        val cmds = listOf(
            "settings put global animator_duration_scale 1",
            "settings put global transition_animation_scale 1",
            "settings put global window_animation_scale 1",
            "cmd power set-fixed-performance-mode-enabled false",
            "for f in ${govPaths.joinToString(" ")}; do echo $saved > \$f 2>/dev/null; done"
        )
        val ok = GamingShell.runAll(mode, cmds)
        prefs.edit().putBoolean("boost_active", false).remove("saved_gov").apply()
        return ok
    }

    fun isActive(): Boolean = prefs.getBoolean("boost_active", false)
}
