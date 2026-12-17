package com.naitik.gaming

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class GamingVibration(private val context: Context) {

    private fun getVibrator(): Vibrator {
        return if (Build.VERSION.SDK_INT >= 31) {
            val manager = context.getSystemService(
                Context.VIBRATOR_MANAGER_SERVICE
            ) as VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(
                Context.VIBRATOR_SERVICE
            ) as Vibrator
        }
    }

    fun vibrate(duration: Long = 100L) {
        val vibrator = getVibrator()

        if (!vibrator.hasVibrator()) return

        if (Build.VERSION.SDK_INT >= 26) {
            vibrator.vibrate(
                VibrationEffect.createOneShot(
                    duration.coerceIn(1L, 1000L),
                    VibrationEffect.DEFAULT_AMPLITUDE
                )
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(duration.coerceIn(1L, 1000L))
        }
    }

    fun stop() {
        getVibrator().cancel()
    }
}
