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
        versionCode = 9
        versionName = "2.6.5"
    }
    buildTypes { release { isMinifyEnabled = false } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies { implementation("androidx.core:core-ktx:1.15.0") }
