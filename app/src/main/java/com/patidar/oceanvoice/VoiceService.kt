package com.patidar.oceanvoice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper

class VoiceService : Service() {

    companion object {
        const val ACTION_STOP = "com.patidar.oceanvoice.STOP"
        const val CH = "ocean_voice"
        const val NID = 7
    }

    private var engine: VoiceEngine? = null
    private var wake: WakeWord? = null
    private val sleep = Runnable { backToWake() }
    private var speaker: Speaker? = null
    private var brain: Brain? = null
    private val h = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        AppState.loadAll()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        try {
            goForeground()
        } catch (e: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (engine == null) {
            brain = Brain(applicationContext)
            speaker = Speaker(this) { replyDone() }
            engine = VoiceEngine(
                this,
                { Prefs.lang },
                { text -> onHeard(text) },
                { p -> AppState.partial = p },
                { on -> AppState.listening = on }
            )
            if (Prefs.wakeEnabled) {
                wake = WakeWord(applicationContext) { onWake() }.also { it.load(); it.start() }
            } else {
                engine?.start()
            }
            AppState.serviceOn = true
        }
        return START_STICKY
    }

    private fun goForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH, "Voice listening", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, VoiceService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE
        )
        val n = Notification.Builder(this, CH)
            .setContentTitle("Patidar Voice sun raha hai")
            .setContentText("Band karne ke liye Stop dabao")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(open)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stop)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NID, n)
        }
    }

    // Wake word suna: ek command ke liye 8 second sunna
    private fun onWake() {
        ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80).also { t ->
            t.startTone(ToneGenerator.TONE_PROP_ACK, 150)
            h.postDelayed({ t.release() }, 300)
        }
        h.postDelayed({
            engine?.paused = false
            engine?.start()
            h.postDelayed(sleep, 8000)
        }, 300)
    }

    private fun backToWake() {
        val w = wake ?: return
        h.removeCallbacks(sleep)
        engine?.stop()
        h.postDelayed({ w.start() }, 700)
    }

    private fun replyDone() {
        if (wake != null) backToWake() else engine?.paused = false
    }

    private fun onHeard(text: String) {
        h.removeCallbacks(sleep)
        brain?.handle(text, bypassWake = wake != null) { reply ->
            AppState.lastHeard = text
            AppState.lastReply = reply
            AppState.addHistory(text, reply)
            if (Prefs.voiceReply) {
                engine?.paused = true
                speaker?.speak(reply, Prefs.lang, Prefs.ttsRate)
                if (wake != null) {
                    h.removeCallbacks(sleep)
                    h.postDelayed(sleep, 15000)
                } else {
                    h.postDelayed({ engine?.paused = false }, 15000)
                }
            }
        }
        if (wake != null && !Prefs.voiceReply) backToWake()
        else if (wake != null) {
            h.removeCallbacks(sleep)
            h.postDelayed(sleep, 15000)
        }
    }

    override fun onDestroy() {
        h.removeCallbacksAndMessages(null)
        wake?.close()
        wake = null
        engine?.stop()
        speaker?.shutdown()
        engine = null
        speaker = null
        AppState.serviceOn = false
        AppState.listening = false
        AppState.partial = ""
        super.onDestroy()
    }
}
