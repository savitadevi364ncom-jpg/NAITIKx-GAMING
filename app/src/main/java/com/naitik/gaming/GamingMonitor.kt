package com.naitik.gaming

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.app.ActivityManager

data class GamingStats(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val usedRamMb: Long,
    val totalRamMb: Long
)

class GamingMonitor(private val context: Context) {

    fun getStats(): GamingStats {
        val batteryIntent = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        val level = batteryIntent?.getIntExtra(
            BatteryManager.EXTRA_LEVEL, 0
        ) ?: 0

        val scale = batteryIntent?.getIntExtra(
            BatteryManager.EXTRA_SCALE, 100
        ) ?: 100

        val batteryPercent = if (scale > 0) {
            (level * 100) / scale
        } else {
            0
        }

        val status = batteryIntent?.getIntExtra(
            BatteryManager.EXTRA_STATUS, -1
        ) ?: -1

        val isCharging =
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val activityManager =
            context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)

        val totalRam = memoryInfo.totalMem / (1024 * 1024)
        val availableRam = memoryInfo.availMem / (1024 * 1024)
        val usedRam = totalRam - availableRam

        return GamingStats(
            batteryPercent,
            isCharging,
            usedRam,
            totalRam
        )
    }
}
