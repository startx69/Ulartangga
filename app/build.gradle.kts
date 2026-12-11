plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.ulartangga"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.ulartangga"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

// Sengaja tanpa dependensi tambahan: seluruh UI dibuat dengan API bawaan Android,
// jadi game 100% offline dan build tidak bergantung pada library lain.
