package com.patidar.oceanvoice

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.ContextCompat

fun granted(ctx: Context, perm: String): Boolean =
    ContextCompat.checkSelfPermission(ctx, perm) == PackageManager.PERMISSION_GRANTED

fun startVoice(ctx: Context) {
    ContextCompat.startForegroundService(ctx, Intent(ctx, VoiceService::class.java))
}

fun stopVoice(ctx: Context) {
    ctx.stopService(Intent(ctx, VoiceService::class.java))
}

fun isAccessEnabled(ctx: Context): Boolean {
    val enabled = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: ""
    return enabled.contains(ctx.packageName + "/") && enabled.contains("ControlService")
}

fun runManual(brain: Brain, cmd: String) {
    brain.handle(cmd, true) { reply ->
        AppState.lastHeard = cmd
        AppState.lastReply = reply
        AppState.addHistory(cmd, reply)
    }
}
