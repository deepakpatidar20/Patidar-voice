package com.patidar.oceanvoice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Settings as SettingsIcon
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val OceanBg = Color(0xFF04121C)
val Teal = Color(0xFF14B8A6)
val OceanBlue = Color(0xFF3B82F6)
val OceanGreen = Color(0xFF22C55E)
val TextHi = Color(0xFFE6F6FF)
val TextLo = Color(0xFF9FB8C8)
val Amber = Color(0xFFFBBF24)
val OnTeal = Color(0xFF00201C)

@Composable
fun OceanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Teal,
            onPrimary = OnTeal,
            secondary = OceanBlue,
            background = OceanBg,
            surface = Color(0xFF0B2230),
            onSurface = TextHi,
            onBackground = TextHi
        ),
        content = content
    )
}

// ---------------------------------------------------------------- background / glass

@Composable
fun GlassBackground(content: @Composable BoxScope.() -> Unit) {
    val inf = rememberInfiniteTransition(label = "bg")
    val a1 by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    val b1 by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(13000, easing = LinearEasing), RepeatMode.Reverse), label = "b")
    val a = if (AppState.animations) a1 else 0.5f
    val b = if (AppState.animations) b1 else 0.5f
    Box(Modifier.fillMaxSize().background(OceanBg)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            fun blob(cx: Float, cy: Float, r: Float, c: Color) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(c.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = r
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )
            }
            blob(w * (0.2f + 0.4f * a), h * (0.15f + 0.2f * b), w * 0.75f, OceanBlue)
            blob(w * (0.9f - 0.4f * b), h * (0.55f + 0.15f * a), w * 0.85f, Teal)
            blob(w * (0.3f + 0.3f * b), h * (0.95f - 0.25f * a), w * 0.75f, OceanGreen)
        }
        content()
    }
}

@Composable
fun Glass(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
            .padding(16.dp),
        content = content
    )
}

// ---------------------------------------------------------------- root

@Composable
fun OceanApp() {
    var tab by remember { mutableIntStateOf(0) }
    GlassBackground {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                when (tab) {
                    0 -> HomeScreen { tab = 2 }
                    1 -> HistoryScreen()
                    else -> SettingsScreen()
                }
            }
            NavBar(tab) { tab = it }
        }
    }
}

@Composable
fun NavBar(tab: Int, onTab: (Int) -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.09f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        NavItem(Icons.Filled.Home, "Home", tab == 0) { onTab(0) }
        NavItem(Icons.Filled.List, "History", tab == 1) { onTab(1) }
        NavItem(Icons.Filled.SettingsIcon, "Settings", tab == 2) { onTab(2) }
    }
}

@Composable
fun NavItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val col = if (selected) Teal else TextLo
    Column(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = col, modifier = Modifier.size(24.dp))
        Text(label, color = col, fontSize = 11.sp)
    }
}

// ---------------------------------------------------------------- home

@Composable
fun HomeScreen(openSettings: () -> Unit) {
    val ctx = LocalContext.current
    val brain = remember { Brain(ctx.applicationContext) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
        if (granted(ctx, Manifest.permission.RECORD_AUDIO)) startVoice(ctx)
    }
    var typed by remember { mutableStateOf("") }

    fun toggle() {
        if (AppState.serviceOn) {
            stopVoice(ctx)
        } else {
            val need = ArrayList<String>()
            if (!granted(ctx, Manifest.permission.RECORD_AUDIO)) need.add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= 33 && !granted(ctx, Manifest.permission.POST_NOTIFICATIONS)) {
                need.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (need.isEmpty()) startVoice(ctx) else launcher.launch(need.toTypedArray())
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Ocean Voice", color = TextHi, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Bolo, phone sun raha hai", color = TextLo, fontSize = 14.sp)
        Spacer(Modifier.height(14.dp))

        if (!AppState.accessOn) {
            Glass(Modifier.fillMaxWidth().clickable { openSettings() }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = Amber, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Accessibility band hai", color = TextHi, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text(
                            "Back, scroll, click, type ke liye Settings mein on karo (tap karo)",
                            color = TextLo, fontSize = 12.sp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        MicButton(AppState.listening, AppState.serviceOn) { toggle() }

        val status = when {
            !AppState.serviceOn -> "Mic dabao aur boliye"
            AppState.listening -> "Sun raha hu..."
            else -> "Tayyar ho raha hu..."
        }
        Text(status, color = TextHi, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(8.dp))
        if (AppState.listening) Waveform()
        if (AppState.partial.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                AppState.partial, color = TextLo, fontSize = 14.sp, fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(16.dp))
        Glass(Modifier.fillMaxWidth()) {
            Text("Aapne kaha", color = Teal, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(
                if (AppState.lastHeard.isBlank()) "-" else AppState.lastHeard,
                color = TextHi, fontSize = 16.sp
            )
            Spacer(Modifier.height(10.dp))
            Text("Jawab", color = Teal, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(
                if (AppState.lastReply.isBlank()) "-" else AppState.lastReply,
                color = TextHi, fontSize = 16.sp
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("WhatsApp kholo", "Torch on", "Volume badhao", "Time kya hai", "Battery kitni hai", "Notification kholo").forEach { c ->
                val sh = RoundedCornerShape(50)
                Box(
                    Modifier
                        .clip(sh)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.2f), sh)
                        .clickable { runManual(brain, c) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) { Text(c, color = TextHi, fontSize = 13.sp) }
            }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it },
            placeholder = { Text("Command type karke test karo...", color = TextLo) },
            singleLine = true,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                IconButton(onClick = {
                    if (typed.isNotBlank()) {
                        runManual(brain, typed.trim())
                        typed = ""
                    }
                }) { Icon(Icons.Filled.Send, contentDescription = "Send", tint = Teal) }
            }
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun MicButton(listening: Boolean, on: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(210.dp), contentAlignment = Alignment.Center) {
        if (listening && AppState.animations) {
            val inf = rememberInfiniteTransition(label = "ring")
            val p by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "p")
            val p2 = (p + 0.5f) % 1f
            Box(
                Modifier
                    .size(120.dp)
                    .graphicsLayer {
                        scaleX = 1f + 0.8f * p
                        scaleY = 1f + 0.8f * p
                        alpha = 0.6f * (1f - p)
                    }
                    .border(2.dp, Teal, CircleShape)
            )
            Box(
                Modifier
                    .size(120.dp)
                    .graphicsLayer {
                        scaleX = 1f + 0.8f * p2
                        scaleY = 1f + 0.8f * p2
                        alpha = 0.6f * (1f - p2)
                    }
                    .border(2.dp, OceanBlue, CircleShape)
            )
        }
        Box(
            Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(if (on) Teal else Color.White.copy(alpha = 0.12f))
                .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(R.drawable.ic_mic), contentDescription = "Mic",
                tint = if (on) OnTeal else TextHi, modifier = Modifier.size(52.dp)
            )
        }
    }
}

@Composable
fun Waveform() {
    val inf = rememberInfiniteTransition(label = "wave")
    Row(
        Modifier.height(36.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until 7) {
            val hh by inf.animateFloat(
                0.2f, 1f,
                infiniteRepeatable(tween(500 + i * 70, easing = LinearEasing), RepeatMode.Reverse),
                label = "w$i"
            )
            Box(
                Modifier
                    .width(5.dp)
                    .fillMaxHeight(hh)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Teal)
            )
        }
    }
}

// ---------------------------------------------------------------- history

@Composable
fun HistoryScreen() {
    val fmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "History", color = TextHi, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { AppState.clearHistory() }) { Text("Saaf karo", color = Teal) }
        }
        if (AppState.history.isEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text("Abhi tak koi command nahi.", color = TextLo)
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 12.dp)) {
            items(AppState.history) { h ->
                Glass(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    Text(fmt.format(Date(h.time)), color = TextLo, fontSize = 11.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(h.heard, color = TextHi, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(4.dp))
                    Text(h.reply, color = Teal, fontSize = 14.sp)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- settings

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextHi,
    unfocusedTextColor = TextHi,
    focusedBorderColor = Teal,
    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
    focusedLabelColor = Teal,
    unfocusedLabelColor = TextLo,
    cursorColor = Teal
)

@Composable
fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(
        title, color = Teal, fontSize = 13.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 6.dp, top = 16.dp, bottom = 6.dp)
    )
    Glass(Modifier.fillMaxWidth(), content)
}

@Composable
fun SwitchRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TextHi, fontSize = 15.sp)
            if (sub.isNotEmpty()) Text(sub, color = TextLo, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Teal, checkedThumbColor = Color.White)
        )
    }
}

@Composable
fun PermRow(title: String, sub: String, ok: Boolean, action: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (ok) OceanGreen else Amber)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TextHi, fontSize = 15.sp)
            Text(sub, color = TextLo, fontSize = 12.sp)
        }
        if (ok) {
            Text("Done", color = OceanGreen, fontSize = 13.sp)
        } else {
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = Teal, contentColor = OnTeal),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
            ) { Text(action, fontSize = 13.sp) }
        }
    }
}

@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    val tick = AppState.resumeTick
    var bump by remember { mutableIntStateOf(0) }

    var key by remember { mutableStateOf(Prefs.apiKey) }
    var showKey by remember { mutableStateOf(false) }
    var model by remember { mutableStateOf(Prefs.model) }
    var testMsg by remember { mutableStateOf("") }
    var lang by remember { mutableStateOf(Prefs.lang) }
    var wakeOn by remember { mutableStateOf(Prefs.wakeEnabled) }
    var wakeWord by remember { mutableStateOf(Prefs.wakeWord) }
    var voiceReply by remember { mutableStateOf(Prefs.voiceReply) }
    var rate by remember { mutableFloatStateOf(Prefs.ttsRate) }
    var keepBg by remember { mutableStateOf(Prefs.keepBg) }
    var confirm by remember { mutableStateOf(Prefs.confirmSensitive) }
    var anim by remember { mutableStateOf(Prefs.animations) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ -> bump++ }

    val micOk = remember(tick, bump) { granted(ctx, Manifest.permission.RECORD_AUDIO) }
    val contactsOk = remember(tick, bump) {
        granted(ctx, Manifest.permission.READ_CONTACTS) && granted(ctx, Manifest.permission.CALL_PHONE)
    }
    val overlayOk = remember(tick, bump) { Settings.canDrawOverlays(ctx) }
    val writeOk = remember(tick, bump) { Settings.System.canWrite(ctx) }
    val battOk = remember(tick, bump) {
        (ctx.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(ctx.packageName)
    }

    fun launch(i: Intent) {
        try { ctx.startActivity(i) } catch (e: Exception) { }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text("Settings", color = TextHi, fontSize = 24.sp, fontWeight = FontWeight.Bold)

        Section("AI (GEMINI)") {
            OutlinedTextField(
                value = key,
                onValueChange = { key = it; Prefs.apiKey = it.trim() },
                label = { Text("Gemini API key") },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    TextButton(onClick = { showKey = !showKey }) { Text(if (showKey) "Hide" else "Show", color = Teal) }
                },
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = model,
                onValueChange = { model = it; Prefs.model = it.trim() },
                label = { Text("Gemini model name") },
                singleLine = true,
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = {
                        if (Prefs.apiKey.isBlank()) {
                            testMsg = "Pehle API key daalo"
                        } else {
                            testMsg = "Test ho raha hai..."
                            val k = Prefs.apiKey
                            val m = Prefs.model
                            Thread {
                                val r = Gemini.ask(k, m, "Reply with the single word: ready")
                                Handler(Looper.getMainLooper()).post {
                                    testMsg = if (r.ok) "Key sahi hai: " + r.text.take(40) else r.text.take(160)
                                }
                            }.start()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Teal, contentColor = OnTeal)
                ) { Text("Key test karo") }
                Spacer(Modifier.width(10.dp))
                TextButton(onClick = { launch(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))) }) {
                    Text("Free key lo", color = Teal)
                }
            }
            if (testMsg.isNotEmpty()) Text(testMsg, color = TextLo, fontSize = 12.sp)
            Text(
                "Key phone mein encrypted store hoti hai. Kisi ko share mat karo.",
                color = TextLo, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp)
            )
        }

        Section("VOICE") {
            Text("Bhasha", color = TextHi, fontSize = 15.sp)
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("hi-IN" to "Hindi / Hinglish", "en-IN" to "English (India)", "en-US" to "English (US)").forEach { (code, name) ->
                    FilterChip(
                        selected = lang == code,
                        onClick = { lang = code; Prefs.lang = code },
                        label = { Text(name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Teal.copy(alpha = 0.35f),
                            selectedLabelColor = TextHi,
                            labelColor = TextLo
                        )
                    )
                }
            }
            SwitchRow("Wake word", "Sirf wake word ke baad hi command chalega", wakeOn) { wakeOn = it; Prefs.wakeEnabled = it }
            if (wakeOn) {
                OutlinedTextField(
                    value = wakeWord,
                    onValueChange = { wakeWord = it; Prefs.wakeWord = it.trim() },
                    label = { Text("Wake word (jaise: patidar)") },
                    singleLine = true,
                    colors = fieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            SwitchRow("Voice reply", "App bolkar jawab dega", voiceReply) { voiceReply = it; Prefs.voiceReply = it }
            Text("Bolne ki speed", color = TextHi, fontSize = 15.sp, modifier = Modifier.padding(top = 6.dp))
            Slider(
                value = rate,
                onValueChange = { rate = it; Prefs.ttsRate = it },
                valueRange = 0.6f..1.6f,
                colors = SliderDefaults.colors(thumbColor = Teal, activeTrackColor = Teal)
            )
        }

        Section("BACKGROUND AUR SAFETY") {
            SwitchRow("Background mein sunta rahe", "Off karoge to app se bahar jaate hi mic band", keepBg) { keepBg = it; Prefs.keepBg = it }
            SwitchRow("Call se pehle confirm", "Galti se call lagne se bachata hai", confirm) { confirm = it; Prefs.confirmSensitive = it }
        }

        Section("PERMISSIONS") {
            PermRow("Microphone", "Voice sunne ke liye", micOk, "Allow") {
                val need = ArrayList<String>()
                need.add(Manifest.permission.RECORD_AUDIO)
                if (Build.VERSION.SDK_INT >= 33) need.add(Manifest.permission.POST_NOTIFICATIONS)
                permLauncher.launch(need.toTypedArray())
            }
            PermRow("Accessibility", "Back, scroll, click, type, screenshot, lock", AppState.accessOn, "Enable") {
                launch(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
            PermRow("Display over other apps", "Background se app kholne ke liye", overlayOk, "Allow") {
                launch(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + ctx.packageName)))
            }
            PermRow("Contacts + Call", "Naam bolkar call karne ke liye", contactsOk, "Allow") {
                permLauncher.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE))
            }
            PermRow("Modify system settings", "Brightness control ke liye", writeOk, "Allow") {
                launch(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + ctx.packageName)))
            }
            PermRow("Battery unrestricted", "Background mein band hone se bachata hai", battOk, "Allow") {
                launch(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + ctx.packageName)))
            }
        }

        Section("APP") {
            SwitchRow("Animations", "Ocean glass animation on/off (battery bachane ke liye)", anim) {
                anim = it
                Prefs.animations = it
                AppState.animations = it
            }
            TextButton(onClick = { AppState.clearHistory() }) { Text("History saaf karo", color = Teal) }
            Text("Ocean Voice 3.0.0  -  Ocean glass theme", color = TextLo, fontSize = 12.sp)
        }

        Section("COMMANDS KI LIST") {
            val lines = listOf(
                "WhatsApp kholo / open YouTube",
                "Rahul ko call karo / call 98xxxxxxxx",
                "Torch on / torch off",
                "Volume badhao / volume 50 / mute",
                "Brightness kam karo / brightness 80",
                "Wifi / Bluetooth / Location settings kholo",
                "Back / Home / Recent / Notification / Screenshot",
                "Scroll down / scroll up / swipe left / swipe right",
                "Settings par click karo / likho hello kaise ho",
                "Screen padho (screen ka text bolega)",
                "YouTube par arijit singh chalao",
                "Delhi ka rasta batao / google par weather search karo",
                "5 minute ka timer / alarm 7:30",
                "Gaana chalao / next gaana / pause",
                "Phone lock karo (Accessibility chahiye)",
                "Kuch bhi poochho: Gemini jawab dega"
            )
            lines.forEach { Text("- $it", color = TextHi, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp)) }
        }
        Spacer(Modifier.height(24.dp))
    }
}
