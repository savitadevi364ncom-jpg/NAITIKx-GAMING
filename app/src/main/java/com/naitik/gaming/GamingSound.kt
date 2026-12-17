package com.naitik.gaming

import android.content.Context
import android.media.AudioManager

data class VolumeInfo(
    val currentVolume: Int,
    val maximumVolume: Int
)

class GamingSound(context: Context) {

    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun getMediaVolume(): VolumeInfo {
        return VolumeInfo(
            currentVolume = audioManager.getStreamVolume(
                AudioManager.STREAM_MUSIC
            ),
            maximumVolume = audioManager.getStreamMaxVolume(
                AudioManager.STREAM_MUSIC
            )
        )
    }

    fun setMediaVolume(volume: Int) {
        val max = audioManager.getStreamMaxVolume(
            AudioManager.STREAM_MUSIC
        )

        audioManager.setStreamVolume(
            AudioManager.STREAM_MUSIC,
            volume.coerceIn(0, max),
            0
        )
    }

    fun muteMedia() {
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_MUTE,
            0
        )
    }

    fun unmuteMedia() {
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_UNMUTE,
            0
        )
    }
}
