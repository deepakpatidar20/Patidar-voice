package com.patidar.oceanvoice

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class VoiceEngine(
    private val ctx: Context,
    private val langProvider: () -> String,
    private val onResult: (String) -> Unit,
    private val onPartial: (String) -> Unit,
    private val onState: (Boolean) -> Unit
) {
    private var rec: SpeechRecognizer? = null
    private var running = false
    private val h = Handler(Looper.getMainLooper())

    @Volatile
    var paused = false
        set(v) {
            field = v
            // App ke bolne se pehle awaaz wapas chalu
            if (v) BeepMute.release() else if (running) BeepMute.update(ctx)
        }

    // Har second check: gaana/video chal raha ho to mute hata do
    private val beepWatch = object : Runnable {
        override fun run() {
            if (!running) return
            if (!paused) BeepMute.update(ctx)
            h.postDelayed(this, 1000)
        }
    }

    fun start() {
        running = true
        beepWatch.run()
        begin()
    }

    fun stop() {
        running = false
        h.removeCallbacksAndMessages(null)
        try { rec?.destroy() } catch (e: Exception) { }
        rec = null
        // Aakhri beep ke baad unmute
        Handler(Looper.getMainLooper()).postDelayed({ BeepMute.release() }, 600)
        onState(false)
    }

    private fun restart(delay: Long) {
        if (!running) return
        h.postDelayed({ begin() }, delay)
    }

    private fun begin() {
        if (!running) return
        if (paused) {
            h.postDelayed({ begin() }, 500)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
            onPartial("Speech recognition available nahi hai")
            restart(5000)
            return
        }
        BeepMute.update(ctx)
        try {
            rec?.destroy()
            val r = SpeechRecognizer.createSpeechRecognizer(ctx)
            r.setRecognitionListener(listener)
            rec = r
            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, langProvider())
            i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, ctx.packageName)
            r.startListening(i)
        } catch (e: Exception) {
            restart(1500)
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) { onState(true) }
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onError(error: Int) {
            onPartial("")
            if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                onPartial("Mic permission chahiye")
                running = false
                BeepMute.release()
                onState(false)
                return
            }
            val quick = error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
            restart(if (quick) 300 else 1200)
        }

        override fun onResults(results: Bundle?) {
            val t = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            onPartial("")
            if (!paused && !t.isNullOrBlank()) onResult(t)
            restart(400)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val t = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (!t.isNullOrBlank()) onPartial(t)
        }
    }
}
