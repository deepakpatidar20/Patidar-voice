package com.patidar.oceanvoice

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class Speaker(ctx: Context, private val onDone: () -> Unit) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private val main = Handler(Looper.getMainLooper())

    init {
        tts = TextToSpeech(ctx.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) { main.post { onDone() } }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { main.post { onDone() } }
                })
            }
        }
    }

    fun speak(text: String, lang: String, rate: Float) {
        if (!ready) {
            onDone()
            return
        }
        val loc = if (lang.startsWith("hi")) Locale("hi", "IN") else Locale("en", "IN")
        tts?.language = loc
        tts?.setSpeechRate(rate)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "u" + System.nanoTime())
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
        }
    }
}
