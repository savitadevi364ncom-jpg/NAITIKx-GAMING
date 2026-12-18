package com.naitik.gaming

import android.graphics.Color

/** All screen values are normalised 0f..1f. */
data class TargetBox(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val aimX: Float,
    val aimY: Float,
    val label: String = "ENEMY",
    val distance: Float = 0f,
    val health: Int = 100,
    val visible: Boolean = true,
    val color: Int = Color.parseColor("#FF3B30")
)

object VisionState {
    @Volatile var boxes: List<TargetBox> = emptyList()
}
