// Runs the app's own models, rules and renderer on a computer, with no phone and no Android SDK.
plugins {
    kotlin("jvm") version "2.1.21"
    application
}

repositories { mavenCentral() }

val app = "../app/src"
sourceSets {
    main { kotlin.srcDir("$app/main/java"); kotlin.exclude("**/MainActivity.kt", "**/Ar*.kt", "**/Ui*.kt") }
    test { kotlin.srcDir("$app/test/java") }
}

dependencies {
    val lwjgl = "3.3.6"
    for (part in listOf("lwjgl", "lwjgl-egl", "lwjgl-opengles")) implementation("org.lwjgl:$part:$lwjgl")
    for (part in listOf("lwjgl", "lwjgl-opengles")) runtimeOnly("org.lwjgl:$part:$lwjgl:natives-linux")
    testImplementation("junit:junit:4.13.2")
}

application { mainClass = "PreviewKt" }
tasks.named<JavaExec>("run") { environment("EGL_PLATFORM", "surfaceless") }
