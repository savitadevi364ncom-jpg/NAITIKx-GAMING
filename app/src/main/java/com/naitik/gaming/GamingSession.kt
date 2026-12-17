package com.naitik.gaming

import android.os.SystemClock

class GamingSession {

    private var startTime = 0L
    private var elapsedBeforePause = 0L
    private var isRunning = false

    fun start() {
        if (isRunning) return

        startTime = SystemClock.elapsedRealtime()
        isRunning = true
    }

    fun pause() {
        if (!isRunning) return

        elapsedBeforePause +=
            SystemClock.elapsedRealtime() - startTime

        isRunning = false
    }

    fun reset() {
        startTime = 0L
        elapsedBeforePause = 0L
        isRunning = false
    }

    fun getElapsedMillis(): Long {
        return elapsedBeforePause +
            if (isRunning) {
                SystemClock.elapsedRealtime() - startTime
            } else {
                0L
            }
    }

    fun getFormattedTime(): String {
        val totalSeconds = getElapsedMillis() / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60

        return String.format(
            "%02d:%02d:%02d",
            hours,
            minutes,
            seconds
        )
    }

    fun isActive(): Boolean = isRunning
}
