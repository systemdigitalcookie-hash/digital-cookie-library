plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.digitalcookie.djdecks"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.digitalcookie.djdecks"
        minSdk = 30
        targetSdk = 35
        versionCode = 12
        versionName = "1.2"
    }
    // One shared test key, so a new build installs over the old one.
    signingConfigs.getByName("debug") { storeFile = file("debug.keystore") }
    // Sound needs the phone's fully optimised code, which it withholds from debuggable apps.
    buildTypes { debug { isDebuggable = false } }
    androidResources { noCompress += "ogg" }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.window:window:1.5.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
