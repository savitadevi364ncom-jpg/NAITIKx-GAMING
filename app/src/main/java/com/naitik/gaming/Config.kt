package com.naitik.gaming

object Config {
    @Volatile var espEnabled: Boolean = true
    @Volatile var drawBox: Boolean = true
    @Volatile var drawLine: Boolean = true
    @Volatile var drawName: Boolean = true
    @Volatile var drawDistance: Boolean = true
    @Volatile var drawHealth: Boolean = true

    @Volatile var aimbot: Boolean = false
    @Volatile var aimFov: Float = 0.16f
    @Volatile var aimDelayMs: Long = 130L

    @Volatile var rootOk: Boolean = false
}
