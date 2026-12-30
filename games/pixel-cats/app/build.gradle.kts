plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.digitalcookie.pixelcats"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.digitalcookie.pixelcats"
        minSdk = 28
        targetSdk = 35
        versionCode = 1
        versionName = "0.1"
        ndk { abiFilters += "arm64-v8a" } // 64-bit phones only, to keep the app small
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("com.google.ar:core:1.58.0")
    implementation("com.google.mediapipe:tasks-vision:1.5.0")
    testImplementation("junit:junit:4.13.2")
}

// The hand model is 8 MB, so it is downloaded on the first build instead of kept in git.
val handModel = file("src/main/assets/hand_landmarker.task")
val downloadHandModel by tasks.registering {
    outputs.file(handModel)
    doLast {
        if (!handModel.exists()) {
            val url = "https://storage.googleapis.com/mediapipe-models/hand_landmarker/hand_landmarker/float16/1/hand_landmarker.task"
            val part = file("${handModel.path}.part")
            ant.invokeMethod("get", mapOf("src" to url, "dest" to part))
            part.renameTo(handModel)
        }
    }
}
tasks.named("preBuild") { dependsOn(downloadHandModel) }
