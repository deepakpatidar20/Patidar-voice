package com.patidar.oceanvoice

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Prefs.init(this)
        AppState.loadAll()
        setContent {
            OceanTheme {
                OceanApp()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AppState.accessOn = isAccessEnabled(this)
        AppState.resumeTick = AppState.resumeTick + 1
    }

    override fun onStop() {
        super.onStop()
        if (!Prefs.keepBg && !isChangingConfigurations) {
            stopService(Intent(this, VoiceService::class.java))
        }
    }
}
