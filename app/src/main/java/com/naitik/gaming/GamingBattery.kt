package com.naitik.gaming

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager

data class BatteryStatus(
    val percentage: Int,
    val charging: Boolean,
    val health: Int
)

class GamingBattery(private val context: Context) {

    fun getBatteryStatus(): BatteryStatus {
        val battery = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        val level = battery?.getIntExtra(
            BatteryManager.EXTRA_LEVEL, 0
        ) ?: 0

        val scale = battery?.getIntExtra(
            BatteryManager.EXTRA_SCALE, 100
        ) ?: 100

        val percentage = if (scale > 0) {
            (level * 100) / scale
        } else {
            0
        }

        val status = battery?.getIntExtra(
            BatteryManager.EXTRA_STATUS, -1
        ) ?: -1

        val health = battery?.getIntExtra(
            BatteryManager.EXTRA_HEALTH, -1
        ) ?: -1

        return BatteryStatus(
            percentage = percentage,
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL,
            health = health
        )
    }
}
