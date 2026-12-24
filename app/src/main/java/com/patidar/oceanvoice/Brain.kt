package com.patidar.oceanvoice

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.Settings
import android.view.KeyEvent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class Brain(private val ctx: Context) {

    private val main = Handler(Looper.getMainLooper())
    private var pending: (() -> String)? = null
    private var awakeUntil = 0L
    private var appCache: List<AppInfo> = emptyList()
    private var appCacheAt = 0L
    private var torchOn = false

    data class AppInfo(val label: String, val pkg: String)

    companion object {
        private val OPEN = arrayOf(
            "open", "kholo", "khol", "kholiye", "खोलो", "खोल", "खोलिए", "chalu", "चालू",
            "start", "launch", "chalao", "चलाओ", "लॉन्च"
        )
        private val FILL = arrayOf(
            "please", "pls", "ko", "par", "pe", "me", "mein", "में", "पर", "पे", "को", "का", "की", "के",
            "ka", "ki", "ke", "mujhe", "मुझे", "ek", "एक", "the", "to", "for", "on", "kar", "karo", "do",
            "dena", "करो", "कर", "दो", "देना", "zara", "jarvis", "hey", "hello", "ji", "जी", "app", "ऐप",
            "एप", "एप्प", "application"
        )
        private val ALIASES = mapOf(
            "व्हाट्सएप" to "whatsapp", "वॉट्सऐप" to "whatsapp", "व्हाट्सऐप" to "whatsapp",
            "वाट्सएप" to "whatsapp", "वाट्सऐप" to "whatsapp", "व्हाट्सअप" to "whatsapp",
            "यूट्यूब" to "youtube", "यूटयूब" to "youtube", "कैमरा" to "camera", "गैलरी" to "gallery",
            "क्रोम" to "chrome", "सेटिंग" to "settings", "सेटिंग्स" to "settings",
            "इंस्टाग्राम" to "instagram", "फेसबुक" to "facebook", "गूगल" to "google",
            "मैप्स" to "maps", "जीमेल" to "gmail", "टेलीग्राम" to "telegram", "फोनपे" to "phonepe",
            "पेटीएम" to "paytm", "स्नैपचैट" to "snapchat", "कैलकुलेटर" to "calculator",
            "घड़ी" to "clock", "क्लॉक" to "clock", "म्यूजिक" to "music", "फोन" to "phone",
            "मैसेज" to "messages", "संदेश" to "messages", "कॉन्टैक्ट्स" to "contacts",
            "फाइल्स" to "files", "प्ले" to "play", "स्टोर" to "store", "स्पॉटिफाई" to "spotify",
            "नेटफ्लिक्स" to "netflix", "अमेज़न" to "amazon", "अमेजन" to "amazon", "फोटोज" to "photos"
        )
        private val ALT = mapOf(
            "gallery" to listOf("gallery", "photos"),
            "messages" to listOf("messages", "messaging", "sms"),
            "phone" to listOf("phone", "dialer"),
            "camera" to listOf("camera"),
            "clock" to listOf("clock", "alarm")
        )
    }

    private fun hi() = Prefs.lang.startsWith("hi")
    private fun s(h: String, e: String) = if (hi()) h else e
    private val audio get() = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    // ---------- text helpers ----------

    private fun norm(x: String): String =
        x.lowercase().replace(Regex("[,.!?।]"), " ").replace(Regex("\\s+"), " ").trim()

    private fun has(t: String, vararg kws: String): Boolean {
        val toks = t.split(" ")
        return kws.any { k ->
            when {
                k.any { it.code > 127 } -> t.contains(k)
                k.contains(' ') -> t.contains(k)
                else -> toks.any { it == k || (k.length >= 5 && it.startsWith(k)) }
            }
        }
    }

    private fun strip(t: String, vararg extra: String): String {
        val drop = HashSet<String>()
        drop.addAll(extra)
        return t.split(" ").filter { it.isNotBlank() && it !in drop }.joinToString(" ")
    }

    private fun isYes(t: String) = has(
        t, "haan", "han", "ha", "yes", "ok", "okay", "sure", "confirm", "हाँ", "हां", "हा",
        "kar do", "कर दो", "theek hai", "ठीक है"
    )

    private fun isNo(t: String) = has(
        t, "nahi", "nahin", "no", "cancel", "mat", "ruko", "नहीं", "ना", "रुको", "मत"
    )

    private fun safeStart(i: Intent): Boolean {
        return try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun viewUrl(url: String, pkg: String? = null): Boolean {
        if (pkg != null) {
            val a = Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(pkg)
            if (safeStart(a)) return true
        }
        return safeStart(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    // ---------- entry point ----------

    fun handle(raw: String, bypassWake: Boolean = false, say: (String) -> Unit) {
        var t = norm(raw)
        if (t.isEmpty()) return

        if (Prefs.wakeEnabled && !bypassWake && Prefs.wakeWord.isNotBlank()) {
            val w = norm(Prefs.wakeWord)
            val variants = if (w == "patidar") listOf("patidar", "पाटीदार", "पटीदार") else listOf(w)
            var best = -1
            var bestLen = 0
            for (v in variants) {
                val i = t.indexOf(v)
                if (i >= 0 && (best < 0 || i < best)) {
                    best = i
                    bestLen = v.length
                }
            }
            val now = System.currentTimeMillis()
            if (best >= 0) {
                t = t.substring(best + bestLen).trim()
                awakeUntil = now + 8000
                if (t.isEmpty()) {
                    say(s("जी, बोलिए", "Yes, tell me"))
                    return
                }
            } else if (now > awakeUntil) {
                return
            }
        }

        val p = pending
        if (p != null) {
            pending = null
            if (isYes(t)) {
                say(p())
                return
            }
            if (isNo(t)) {
                say(s("ठीक है, रद्द कर दिया", "Okay, cancelled"))
                return
            }
        }

        val r = try {
            route(t)
        } catch (e: Exception) {
            s("कुछ गड़बड़ हो गई", "Something went wrong")
        }
        if (r != null) {
            say(r)
            return
        }
        askGemini(raw, say)
    }

    private fun askGemini(q: String, say: (String) -> Unit) {
        val key = Prefs.apiKey
        if (key.isBlank()) {
            say(
                s(
                    "समझ नहीं आया। सेटिंग्स में Gemini API key डालो, फिर मैं हर सवाल का जवाब दे सकता हूँ।",
                    "I didn't get that. Add a Gemini API key in Settings so I can answer anything."
                )
            )
            return
        }
        val langName = when {
            Prefs.lang.startsWith("hi") -> "Hindi (Devanagari script)"
            else -> "English"
        }
        val prompt = "You are a voice assistant on an Android phone. Reply in $langName, in at most 2 short " +
                "sentences, plain text only, no markdown, no emojis. User said: $q"
        Thread {
            val r = Gemini.ask(key, Prefs.model, prompt)
            main.post {
                say(if (r.ok) r.text else s("AI से जवाब नहीं मिला: ", "AI error: ") + r.text)
            }
        }.start()
    }

    // ---------- accessibility helper ----------

    private fun needAcc() = s(
        "पहले सेटिंग्स में एक्सेसिबिलिटी चालू करें",
        "Please enable Accessibility in Settings first"
    )

    private fun acc(ok: String, fail: String = s("नहीं हो पाया", "Couldn't do that"), f: (ControlService) -> Boolean): String {
        val sv = ControlService.instance ?: return needAcc()
        return if (f(sv)) ok else fail
    }

    // ---------- router ----------

    private fun route(t: String): String? {

        if (has(t, "stop listening", "mic off", "mic band", "sunna band", "सुनना बंद", "माइक बंद", "बंद हो जाओ")) {
            main.postDelayed({ ctx.stopService(Intent(ctx, VoiceService::class.java)) }, 1500)
            return s("ठीक है, सुनना बंद कर रहा हूँ", "Okay, I'll stop listening")
        }

        // call
        if (has(t, "call", "कॉल", "dial", "डायल", "phone karo", "फोन करो", "फोन लगाओ", "phone lagao")) {
            val name = strip(
                t, *FILL, "call", "कॉल", "dial", "डायल", "phone", "फोन", "lagao", "लगाओ", "karo", "करो"
            )
            return doCall(name)
        }

        // timer / alarm
        if (has(t, "timer", "टाइमर")) {
            val n = Regex("\\d+").find(t)?.value?.toIntOrNull()
                ?: return s("कितने मिनट का टाइमर?", "How long should the timer be?")
            val secs = when {
                has(t, "second", "seconds", "sec", "सेकंड", "सेकेंड") -> n
                has(t, "hour", "hours", "ghante", "ghanta", "घंटे", "घंटा") -> n * 3600
                else -> n * 60
            }
            val i = Intent(AlarmClock.ACTION_SET_TIMER)
                .putExtra(AlarmClock.EXTRA_LENGTH, secs)
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            return if (safeStart(i)) s("टाइमर सेट कर दिया", "Timer set") else s("टाइमर ऐप नहीं मिला", "No timer app found")
        }
        if (has(t, "alarm", "अलार्म")) {
            val m = Regex("(\\d{1,2})(?:[:.](\\d{2}))?").find(t)
                ?: return s("कितने बजे का अलार्म?", "What time should the alarm be?")
            var hr = m.groupValues[1].toInt()
            val mn = m.groupValues[2].toIntOrNull() ?: 0
            if (has(t, "pm", "shaam", "sham", "शाम", "raat", "रात", "dopahar", "दोपहर") && hr < 12) hr += 12
            if (hr > 23 || mn > 59) return s("समय सही नहीं है", "That time looks invalid")
            val i = Intent(AlarmClock.ACTION_SET_ALARM)
                .putExtra(AlarmClock.EXTRA_HOUR, hr)
                .putExtra(AlarmClock.EXTRA_MINUTES, mn)
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            return if (safeStart(i)) s("अलार्म सेट कर दिया", "Alarm set") else s("क्लॉक ऐप नहीं मिला", "No clock app found")
        }

        // torch
        if (has(t, "torch", "flashlight", "flash", "टॉर्च", "फ्लैश", "tarch")) {
            val on = !has(t, "off", "band", "बंद", "बन्द")
            return if (setTorch(on)) s(if (on) "टॉर्च चालू" else "टॉर्च बंद", if (on) "Torch on" else "Torch off")
            else s("टॉर्च नहीं मिली", "No flashlight found")
        }

        // volume
        if (has(t, "volume", "वॉल्यूम", "आवाज", "awaaz", "awaz")) return volume(t)

        // brightness
        if (has(t, "brightness", "ब्राइटनेस", "roshni", "रोशनी")) return brightness(t)

        // media keys
        if (has(t, "next", "agla", "अगला") && has(t, "song", "gaana", "gana", "गाना", "track", "music")) {
            mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT); return s("अगला गाना", "Next track")
        }
        if (has(t, "previous", "pichla", "पिछला") && has(t, "song", "gaana", "gana", "गाना", "track", "music")) {
            mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS); return s("पिछला गाना", "Previous track")
        }
        if (has(t, "pause", "रोको", "roko") && !has(t, "youtube", "यूट्यूब")) {
            mediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE); return s("रोक दिया", "Paused")
        }
        if (has(t, "music", "gaana", "gana", "गाना", "song", "संगीत") && has(t, "chalu", "chalao", "play", "चलाओ", "चालू", "resume") &&
            !has(t, "youtube", "यूट्यूब", "spotify", "स्पॉटिफाई")
        ) {
            mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY); return s("गाना चला रहा हूँ", "Playing music")
        }

        // info
        if (has(t, "battery", "बैटरी")) {
            if (has(t, "saver", "सेवर")) {
                safeStart(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
                return s("बैटरी सेवर सेटिंग खोल दी", "Opened battery saver settings")
            }
            val bm = ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            return s("बैटरी $pct प्रतिशत है", "Battery is at $pct percent")
        }
        if (has(t, "time", "samay", "समय", "baje", "बजे", "टाइम") &&
            has(t, "kya", "kitne", "कितने", "क्या", "what", "tell", "batao", "बताओ", "current")
        ) {
            val f = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
            return s("अभी $f बजे हैं", "It's $f")
        }
        if (has(t, "date", "तारीख", "tareekh", "din", "दिन", "day") &&
            has(t, "aaj", "आज", "today", "what", "kya", "क्या")
        ) {
            val f = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())
            return s("आज $f है", "Today is $f")
        }

        // settings panels
        val panel: Pair<String, String>? = when {
            has(t, "wifi", "wi-fi", "wi fi", "वाईफाई", "वाई-फाई", "वाई फाई") -> Settings.ACTION_WIFI_SETTINGS to "Wi-Fi"
            has(t, "bluetooth", "ब्लूटूथ") -> Settings.ACTION_BLUETOOTH_SETTINGS to "Bluetooth"
            has(t, "airplane", "flight mode", "एयरप्लेन", "हवाई जहाज") -> Settings.ACTION_AIRPLANE_MODE_SETTINGS to "Airplane mode"
            has(t, "location", "gps", "लोकेशन") -> Settings.ACTION_LOCATION_SOURCE_SETTINGS to "Location"
            has(t, "hotspot", "हॉटस्पॉट") -> Settings.ACTION_WIRELESS_SETTINGS to "Hotspot"
            has(t, "display", "डिस्प्ले") -> Settings.ACTION_DISPLAY_SETTINGS to "Display"
            has(t, "nfc", "एनएफसी") -> Settings.ACTION_NFC_SETTINGS to "NFC"
            has(t, "dnd", "do not disturb", "डू नॉट डिस्टर्ब", "sound settings") -> Settings.ACTION_SOUND_SETTINGS to "Sound"
            else -> null
        }
        if (panel != null) {
            safeStart(Intent(panel.first))
            return s("${panel.second} सेटिंग खोल दी, वहाँ से चालू या बंद करें", "Opened ${panel.second} settings")
        }

        // accessibility based phone control
        if (has(t, "screenshot", "स्क्रीनशॉट", "screen shot")) {
            if (Build.VERSION.SDK_INT < 28) return s("यह फ़ोन स्क्रीनशॉट कमांड सपोर्ट नहीं करता", "Screenshot not supported on this Android")
            return acc(s("स्क्रीनशॉट ले लिया", "Screenshot taken")) { it.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT) }
        }
        if (has(t, "lock", "लॉक") && !has(t, "unlock", "अनलॉक")) {
            if (Build.VERSION.SDK_INT < 28) return s("यह फ़ोन लॉक कमांड सपोर्ट नहीं करता", "Lock not supported on this Android")
            return acc(s("फ़ोन लॉक कर रहा हूँ", "Locking the phone")) { it.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN) }
        }
        if (has(t, "quick settings", "क्विक सेटिंग")) {
            return acc(s("क्विक सेटिंग्स खोल दी", "Opened quick settings")) { it.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS) }
        }
        if (has(t, "notification", "notifications", "नोटिफिकेशन", "नोटिफ़िकेशन")) {
            return acc(s("नोटिफिकेशन खोल दिए", "Opened notifications")) { it.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS) }
        }
        if (has(t, "recent", "recents", "रिसेंट", "multitask", "मल्टीटास्क")) {
            return acc(s("रिसेंट ऐप्स खोल दिए", "Opened recent apps")) { it.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS) }
        }
        if (has(t, "back", "peeche", "piche", "पीछे", "वापस", "wapas")) {
            return acc(s("पीछे गया", "Went back")) { it.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK) }
        }
        if (has(t, "home", "होम", "ghar", "घर") || has(t, "close", "exit", "band karo", "बंद करो", "बंद कर दो")) {
            return acc(s("होम स्क्रीन पर आ गया", "Went to home screen")) { it.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME) }
        }
        if (has(t, "scroll", "स्क्रॉल", "swipe", "स्वाइप", "neeche", "नीचे", "niche", "upar", "ऊपर")) {
            val up = has(t, "up", "upar", "ऊपर")
            val left = has(t, "left", "लेफ्ट", "बाएं", "baye", "bayen")
            val right = has(t, "right", "राइट", "दाएं", "daye", "dayen")
            return acc(s("हो गया", "Done")) {
                when {
                    left -> it.swipe(0.8f, 0.5f, 0.2f, 0.5f)
                    right -> it.swipe(0.2f, 0.5f, 0.8f, 0.5f)
                    up -> it.swipe(0.5f, 0.3f, 0.5f, 0.75f)
                    else -> it.swipe(0.5f, 0.75f, 0.5f, 0.3f)
                }
            }
        }
        if (has(t, "read screen", "screen padho", "स्क्रीन पढ़ो", "स्क्रीन पर क्या", "screen par kya", "whats on screen")) {
            val sv = ControlService.instance ?: return needAcc()
            val txt = sv.readScreen()
            return if (txt.isBlank()) s("स्क्रीन पर पढ़ने लायक कुछ नहीं मिला", "Nothing readable on screen") else txt
        }
        if (has(t, "enter", "एंटर")) {
            return acc(s("एंटर दबा दिया", "Pressed enter")) { it.enter() }
        }
        val typeM = Regex("^(?:.*\\s)?(?:likho|likh|लिखो|लिख)(?:\\s+(?:do|दो))?\\s+(.+)$").find(t)
            ?: Regex("^(?:type|टाइप)\\s+(.+)$").find(t)
        if (typeM != null) {
            val txt = typeM.groupValues[1]
            return acc(s("लिख दिया", "Typed it"), s("टाइप करने की जगह नहीं मिली", "No text box in focus")) { it.type(txt) }
        }
        if (has(t, "click", "tap", "press", "क्लिक", "टैप", "दबाओ", "dabao", "dabana", "दबाना")) {
            val label = strip(
                t, *FILL, "click", "tap", "press", "क्लिक", "टैप", "दबाओ", "dabao", "dabana", "दबाना", "button", "बटन"
            )
            if (label.isBlank()) return s("किस पर क्लिक करूँ?", "What should I click?")
            return acc(s("$label दबा दिया", "Clicked $label"), s("$label नहीं मिला", "Couldn't find $label")) { it.click(label) }
        }

        // youtube search / play
        if (has(t, "youtube", "यूट्यूब", "यूटयूब")) {
            val q = strip(
                t, *OPEN, "youtube", "यूट्यूब", "यूटयूब", "search", "सर्च", "play", "प्ले", "dhundo", "ढूंढो",
                "खोजो", "video", "वीडियो", "par", "पर", "on", "में", "mein", "pe", "पे", "per"
            )
            if (q.isNotBlank()) {
                viewUrl("https://www.youtube.com/results?search_query=" + Uri.encode(q), "com.google.android.youtube")
                return s("यूट्यूब पर $q खोज रहा हूँ", "Searching YouTube for $q")
            }
        }

        // maps / navigation
        if (has(t, "navigate", "navigation", "rasta", "रास्ता", "directions", "direction", "नेविगेट", "nearby", "नजदीक")) {
            val place = strip(
                t, *FILL, "navigate", "navigation", "rasta", "रास्ता", "directions", "direction", "नेविगेट",
                "nearby", "नजदीक", "batao", "बताओ", "dikhao", "दिखाओ", "google", "maps", "मैप्स", "गूगल", "तक", "tak", "jana", "जाना", "hai", "है"
            )
            if (place.isBlank()) return s("कहाँ जाना है?", "Where do you want to go?")
            val nav = if (has(t, "nearby", "नजदीक")) "geo:0,0?q=" + Uri.encode(place)
            else "google.navigation:q=" + Uri.encode(place)
            val ok = safeStart(Intent(Intent.ACTION_VIEW, Uri.parse(nav)).setPackage("com.google.android.apps.maps")) ||
                    viewUrl("geo:0,0?q=" + Uri.encode(place))
            return if (ok) s("$place के लिए मैप्स खोल रहा हूँ", "Opening maps for $place") else s("मैप्स नहीं खुला", "Couldn't open maps")
        }

        // google search
        if (has(t, "search", "सर्च", "google", "गूगल", "dhundo", "ढूंढो", "खोजो") && !has(t, "maps", "मैप्स")) {
            val q = strip(
                t, *OPEN, "search", "सर्च", "google", "गूगल", "dhundo", "ढूंढो", "खोजो", "par", "पर", "on",
                "kar", "करो", "karo", "for", "me", "mein", "में", "pe", "पे"
            )
            if (q.isNotBlank()) {
                val ok = safeStart(Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, q)) ||
                        viewUrl("https://www.google.com/search?q=" + Uri.encode(q))
                if (ok) return s("$q खोज रहा हूँ", "Searching for $q")
            }
        }

        // open settings app
        if (has(t, "settings", "सेटिंग", "सेटिंग्स") && has(t, *OPEN)) {
            safeStart(Intent(Settings.ACTION_SETTINGS))
            return s("सेटिंग्स खोल दी", "Opened settings")
        }

        // open app
        val open = has(t, *OPEN)
        val nm = strip(t, *OPEN, *FILL)
        val words = if (nm.isBlank()) 0 else nm.split(" ").size
        if (words > 0 && (open || words <= 2)) {
            val r = openApp(nm, !open)
            if (r != null) return r
            if (open && words <= 3) return s("$nm ऐप नहीं मिला", "Couldn't find the app $nm")
        }
        return null
    }

    // ---------- actions ----------

    private fun doCall(name: String): String {
        if (name.isBlank()) return s("किसे कॉल करूँ?", "Who should I call?")
        val digits = name.filter { it.isDigit() || it == '+' }
        val number: String
        if (digits.count { it.isDigit() } >= 5) {
            number = digits
        } else {
            if (!granted(ctx, Manifest.permission.READ_CONTACTS)) {
                return s("सेटिंग्स में कॉन्टैक्ट्स की अनुमति दें", "Please allow Contacts permission in Settings")
            }
            number = lookupContact(name) ?: return s("$name का नंबर नहीं मिला", "Couldn't find $name in contacts")
        }
        val act: () -> String = {
            dialNumber(number)
            s("$name को कॉल लगा रहा हूँ", "Calling $name")
        }
        if (Prefs.confirmSensitive) {
            pending = act
            awakeUntil = System.currentTimeMillis() + 10000
            return s("$name को कॉल करूँ? हाँ या नहीं बोलिए", "Call $name? Say yes or no")
        }
        return act()
    }

    private fun lookupContact(name: String): String? {
        val c = ctx.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?",
            arrayOf("%$name%"),
            null
        ) ?: return null
        c.use { return if (it.moveToFirst()) it.getString(0) else null }
    }

    private fun dialNumber(n: String) {
        val action = if (granted(ctx, Manifest.permission.CALL_PHONE)) Intent.ACTION_CALL else Intent.ACTION_DIAL
        safeStart(Intent(action, Uri.parse("tel:" + Uri.encode(n))))
    }

    private fun setTorch(on: Boolean): Boolean {
        return try {
            val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = cm.cameraIdList.firstOrNull {
                cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false
            cm.setTorchMode(id, on)
            torchOn = on
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun volume(t: String): String {
        val stream = if (has(t, "ring", "रिंग", "ringer")) AudioManager.STREAM_RING else AudioManager.STREAM_MUSIC
        val max = audio.getStreamMaxVolume(stream)
        val pct = Regex("(\\d{1,3})").find(t)?.value?.toIntOrNull()
        BeepMute.release() // user ka volume command asli awaaz par lage
        val ui = AudioManager.FLAG_SHOW_UI
        try {
            when {
                has(t, "unmute", "अनम्यूट") -> audio.adjustStreamVolume(stream, AudioManager.ADJUST_UNMUTE, ui)
                has(t, "mute", "म्यूट", "silent", "साइलेंट") -> audio.adjustStreamVolume(stream, AudioManager.ADJUST_MUTE, ui)
                pct != null -> audio.setStreamVolume(stream, max * pct.coerceIn(0, 100) / 100, ui)
                has(t, "full", "max", "maximum", "poori", "पूरी") -> audio.setStreamVolume(stream, max, ui)
                has(t, "kam", "कम", "ghata", "ghatao", "घटा", "घटाओ", "down", "decrease", "low") ->
                    repeat(2) { audio.adjustStreamVolume(stream, AudioManager.ADJUST_LOWER, ui) }
                else -> repeat(2) { audio.adjustStreamVolume(stream, AudioManager.ADJUST_RAISE, ui) }
            }
        } catch (e: Exception) {
            return s("वॉल्यूम बदल नहीं पाया", "Couldn't change the volume")
        }
        return s("वॉल्यूम बदल दिया", "Volume adjusted")
    }

    private fun brightness(t: String): String {
        if (!Settings.System.canWrite(ctx)) {
            safeStart(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + ctx.packageName)))
            return s("पहले 'सिस्टम सेटिंग बदलने' की अनुमति दें", "Please allow 'Modify system settings' first")
        }
        val cr = ctx.contentResolver
        val cur = try {
            Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS)
        } catch (e: Exception) {
            128
        }
        val pct = Regex("(\\d{1,3})").find(t)?.value?.toIntOrNull()
        val v = when {
            pct != null -> pct.coerceIn(1, 100) * 255 / 100
            has(t, "full", "max", "maximum", "poori", "पूरी") -> 255
            has(t, "kam", "कम", "ghata", "ghatao", "घटा", "घटाओ", "down", "decrease", "low", "min") -> cur - 60
            else -> cur + 60
        }.coerceIn(1, 255)
        return try {
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, v)
            s("ब्राइटनेस बदल दी", "Brightness changed")
        } catch (e: Exception) {
            s("ब्राइटनेस नहीं बदल पाया", "Couldn't change brightness")
        }
    }

    private fun mediaKey(code: Int) {
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    // ---------- apps ----------

    private fun installed(): List<AppInfo> {
        val now = System.currentTimeMillis()
        if (appCache.isNotEmpty() && now - appCacheAt < 60000) return appCache
        val pm = ctx.packageManager
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        appCache = pm.queryIntentActivities(i, 0).map {
            AppInfo(it.loadLabel(pm).toString().lowercase(), it.activityInfo.packageName)
        }
        appCacheAt = now
        return appCache
    }

    private fun openApp(nameRaw: String, exact: Boolean): String? {
        val toks = nameRaw.split(" ").filter { it.isNotBlank() }.map { ALIASES[it] ?: it }
        val q = toks.joinToString(" ").trim()
        if (q.isEmpty()) return null
        val list = installed()
        val candidates = listOf(q) + (ALT[q] ?: emptyList())
        var hit: AppInfo? = null
        for (c in candidates) {
            hit = list.firstOrNull { it.label == c }
            if (hit != null) break
        }
        if (hit == null && !exact) {
            for (c in candidates) {
                hit = list.filter { it.label.contains(c) }.minByOrNull { it.label.length }
                    ?: list.filter { c.contains(it.label) && it.label.length >= 3 }.maxByOrNull { it.label.length }
                if (hit != null) break
            }
            if (hit == null) hit = list.firstOrNull { l -> toks.all { l.label.contains(it) } }
        }
        val app = hit ?: return null
        val i = ctx.packageManager.getLaunchIntentForPackage(app.pkg) ?: return null
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ctx.startActivity(i)
            s("${app.label} खोल रहा हूँ", "Opening ${app.label}")
        } catch (e: Exception) {
            null
        }
    }
}
