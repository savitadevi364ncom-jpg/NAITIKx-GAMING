package com.naitik.gaming

import android.os.CountDownTimer

class GamingTimer(
    private val onTick: (String) -> Unit,
    private val onFinish: () -> Unit
) {
    private var timer: CountDownTimer? = null

    fun start(minutes: Int) {
        stop()

        val duration = minutes.coerceAtLeast(1) * 60_000L

        timer = object : CountDownTimer(duration, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val totalSeconds = millisUntilFinished / 1000
                val mins = totalSeconds / 60
                val secs = totalSeconds % 60
                onTick(String.format("%02d:%02d", mins, secs))
            }

            override fun onFinish() {
                onTick("00:00")
                onFinish()
            }
        }.start()
    }

    fun stop() {
        timer?.cancel()
        timer = null
    }
}
