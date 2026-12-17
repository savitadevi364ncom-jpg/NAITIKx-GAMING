package com.naitik.gaming

import android.content.Context
import android.media.AudioManager

data class GamingVolume(
    val current: Int,
    val maximum: Int
)

class GamingAudio(context: Context) {

    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun getVolume(): GamingVolume {
        return GamingVolume(
            current = audioManager.getStreamVolume(
                AudioManager.STREAM_MUSIC
            ),
            maximum = audioManager.getStreamMaxVolume(
                AudioManager.STREAM_MUSIC
            )
        )
    }

    fun setVolume(value: Int) {
        val maximum = audioManager.getStreamMaxVolume(
            AudioManager.STREAM_MUSIC
        )

        audioManager.setStreamVolume(
            AudioManager.STREAM_MUSIC,
            value.coerceIn(0, maximum),
            0
        )
    }

    fun increaseVolume() {
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_RAISE,
            0
        )
    }

    fun decreaseVolume() {
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_LOWER,
            0
        )
    }
}
