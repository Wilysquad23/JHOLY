plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.jholy.app"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.jholy2.app"
        minSdk = 29
        targetSdk = 36
        versionCode = 26
        versionName = "3.6.4"
    }
    signingConfigs {
        getByName("debug") {
            storeFile = file("jholy2-debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }
    buildTypes { release { isMinifyEnabled = false } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies { implementation("androidx.core:core-ktx:1.15.0") }
