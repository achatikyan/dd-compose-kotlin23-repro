// Root build. Plugin versions mirror the toolchain where issue #575 reproduces:
// AGP 9.2.1 (built-in Kotlin 2.3.20), Compose compiler 2.3.20, Paparazzi, Datadog Gradle plugin 1.26.0.
plugins {
    id("com.android.application") version "9.2.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.20" apply false
    id("app.cash.paparazzi") version "2.0.0-alpha04" apply false
    id("com.datadoghq.dd-sdk-android-gradle-plugin") version "1.26.0" apply false
}
