plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.patidar.oceanvoice"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.patidar.oceanvoice"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "3.0.0"
    }

    buildFeatures { compose = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}

// Hindi wake word model build ke waqt download hota hai
val wakeModel by tasks.registering {
    val assets = file("src/main/assets")
    doLast {
        val out = assets.resolve("model-hi")
        if (out.resolve("uuid").exists()) return@doLast
        val zip = temporaryDir.resolve("m.zip")
        uri("https://alphacephei.com/vosk/models/vosk-model-small-hi-0.22.zip").toURL()
            .openStream().use { i -> zip.outputStream().use { i.copyTo(it) } }
        copy {
            from(zipTree(zip))
            into(out)
            eachFile { path = path.substringAfter('/') }
            includeEmptyDirs = false
        }
        out.resolve("uuid").writeText("hi-0.22")
    }
}
tasks.named("preBuild") { dependsOn(wakeModel) }

dependencies {
    implementation("net.java.dev.jna:jna:5.13.0@aar")
    implementation("com.alphacephei:vosk-android:0.3.47")
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
}
