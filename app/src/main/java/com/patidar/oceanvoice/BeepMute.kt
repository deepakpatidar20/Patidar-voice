package com.patidar.oceanvoice

import android.content.Context
import android.media.AudioManager

/** Speech recognizer ki "tu tu" beep media stream par bajti hai, use mute rakhta hai. */
object BeepMute {
    private var audio: AudioManager? = null
    private var mutedByUs = false

    fun update(ctx: Context) {
        val a = audio ?: (ctx.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager)
            .also { audio = it }
        if (a.isMusicActive) {
            release()
        } else if (!a.isStreamMute(AudioManager.STREAM_MUSIC)) {
            set(a, AudioManager.ADJUST_MUTE)
            mutedByUs = true
        }
    }

    // Sirf wahi mute hatao jo app ne lagaya tha
    fun release() {
        val a = audio ?: return
        if (!mutedByUs) return
        set(a, AudioManager.ADJUST_UNMUTE)
        mutedByUs = false
    }

    private fun set(a: AudioManager, dir: Int) {
        try {
            a.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, 0)
        } catch (e: SecurityException) {
        }
    }
}
