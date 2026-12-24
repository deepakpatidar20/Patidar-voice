# Ocean Voice 3.0 (Ocean glass theme)

Voice se phone control karne wala Android app. Animated ocean-glass UI, Gemini AI, aur poori settings page.

## Build (GitHub se APK)
1. Is folder ke **andar ki files** (app/, .github/, build.gradle.kts, settings.gradle.kts ...) ko GitHub repo ke **root** mein upload karo.
2. Repo > Actions > "Build APK" > Run workflow (ya bas push karo).
3. Run khatam hone par neeche **Artifacts > ocean-voice-apk** se APK download karo.

## Build (Android Studio)
Folder open karo (JDK 17), Gradle sync hone do, phir Run / Build APK.

## Pehli baar setup (Settings tab mein)
1. Microphone permission allow karo.
2. Accessibility > Ocean Voice > ON (back, scroll, click, type, screenshot, lock ke liye).
3. "Display over other apps" allow karo (background se app kholne ke liye).
4. Contacts + Call allow karo (naam bolkar call ke liye).
5. "Modify system settings" allow karo (brightness ke liye).
6. Battery > Unrestricted karo, warna kuch phones background mein mic band kar dete hain.
7. Gemini API key daalo (https://aistudio.google.com/apikey) aur "Key test karo" dabao.

## Android ki limits
- Shutdown / restart voice se possible nahi (bina root ke).
- Wifi / Bluetooth / Airplane ko Android 10+ mein app seedha on/off nahi kar sakta; app unki settings screen khol deta hai.
- Phone lock Accessibility ke zariye hota hai; unlock voice se nahi hota.
- Background mic Android 14+ aur kuch brands (Xiaomi, Oppo, Vivo) mein restrict ho sakta hai.
- Speech recognizer ke restart par kuch phones par beep aa sakti hai.
- Yeh source code hai, build karke apne phone par test karo.
