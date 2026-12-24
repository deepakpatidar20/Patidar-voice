package com.patidar.oceanvoice

import android.content.Context
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import org.vosk.android.StorageService

/** Offline wake word: internet aur beep ke bina sirf ek shabd ka intezaar. */
class WakeWord(private val ctx: Context, private val onWake: () -> Unit) : RecognitionListener {
    private var model: Model? = null
    private var mic: SpeechService? = null
    private var wanted = false
    private var closed = false

    private val word: String
        get() = Prefs.wakeWord.trim().takeIf { w -> w.any { it in '\u0900'..'\u097F' } } ?: "पाटीदार"

    fun load() {
        StorageService.unpack(ctx, "model-hi", "model",
            { m: Model -> if (closed) m.close() else { model = m; if (wanted) start() } },
            { e -> AppState.partial = "Wake model load nahi hua: ${e.message}" })
    }

    fun start() {
        wanted = true
        val m = model ?: return
        if (mic != null) return
        try {
            val r = Recognizer(m, 16000f, JSONObject.quote(word).let { "[$it, \"[unk]\"]" })
            mic = SpeechService(r, 16000f).also { it.startListening(this) }
            AppState.partial = "\"$word\" boliye"
        } catch (e: Exception) {
            AppState.partial = "Mic chalu nahi hua: ${e.message}"
        }
    }

    fun stop() {
        wanted = false
        mic?.stop()
        mic?.shutdown()
        mic = null
    }

    fun close() {
        closed = true
        stop()
        model?.close()
        model = null
    }

    private fun check(json: String?, key: String) {
        if (!wanted || json == null) return
        if (JSONObject(json).optString(key).contains(word)) {
            stop()
            onWake()
        }
    }

    override fun onPartialResult(hypothesis: String?) = check(hypothesis, "partial")
    override fun onResult(hypothesis: String?) = check(hypothesis, "text")
    override fun onFinalResult(hypothesis: String?) {}
    override fun onError(exception: Exception?) { AppState.partial = "Mic error: ${exception?.message}" }
    override fun onTimeout() {}
}
