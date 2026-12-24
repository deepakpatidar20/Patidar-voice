package com.patidar.oceanvoice

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

object Prefs {
    private var sp: SharedPreferences? = null

    fun init(ctx: Context) {
        if (sp != null) return
        val app = ctx.applicationContext
        sp = try {
            val key = MasterKey.Builder(app).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
            EncryptedSharedPreferences.create(
                app, "ocean_secure", key,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            app.getSharedPreferences("ocean_plain", Context.MODE_PRIVATE)
        }
    }

    private fun p(): SharedPreferences = sp ?: throw IllegalStateException("Prefs.init() not called")

    var apiKey: String
        get() = p().getString("api", "") ?: ""
        set(v) { p().edit().putString("api", v).apply() }

    var model: String
        get() = p().getString("model", "gemini-2.5-flash") ?: "gemini-2.5-flash"
        set(v) { p().edit().putString("model", v).apply() }

    var lang: String
        get() = p().getString("lang", "hi-IN") ?: "hi-IN"
        set(v) { p().edit().putString("lang", v).apply() }

    var wakeEnabled: Boolean
        get() = p().getBoolean("wake_on", false)
        set(v) { p().edit().putBoolean("wake_on", v).apply() }

    var wakeWord: String
        get() = p().getString("wake_word", "patidar") ?: "patidar"
        set(v) { p().edit().putString("wake_word", v).apply() }

    var voiceReply: Boolean
        get() = p().getBoolean("voice_reply", true)
        set(v) { p().edit().putBoolean("voice_reply", v).apply() }

    var ttsRate: Float
        get() = p().getFloat("tts_rate", 1.0f)
        set(v) { p().edit().putFloat("tts_rate", v).apply() }

    var keepBg: Boolean
        get() = p().getBoolean("keep_bg", true)
        set(v) { p().edit().putBoolean("keep_bg", v).apply() }

    var confirmSensitive: Boolean
        get() = p().getBoolean("confirm", true)
        set(v) { p().edit().putBoolean("confirm", v).apply() }

    var animations: Boolean
        get() = p().getBoolean("anim", true)
        set(v) { p().edit().putBoolean("anim", v).apply() }

    var historyJson: String
        get() = p().getString("history", "[]") ?: "[]"
        set(v) { p().edit().putString("history", v).apply() }
}
