import com.datadog.gradle.plugin.InstrumentationMode

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("app.cash.paparazzi")
    id("com.datadoghq.dd-sdk-android-gradle-plugin")
}

// Toggle Compose instrumentation via -Pdatadog.compose=auto|annotation|disable (default: disable).
//
// The bug (issue #575): with AUTO or ANNOTATION on Kotlin 2.3.x, the plugin routes the 2.3 compiler to the
// kotlin22 Kotlin compiler plugin (KCP) module, which miscompiles first-frame composition. The transform
// force-injects Modifier.datadog() into an omitted nullable Modifier? argument, defeating the callee's
// `param ?: <fallback>` elvis and dropping the real sizing modifier, so the element collapses. DISABLE is clean.
datadog {
    composeInstrumentation = when (providers.gradleProperty("datadog.compose").orNull?.lowercase()) {
        "auto" -> InstrumentationMode.AUTO
        "annotation" -> InstrumentationMode.ANNOTATION
        else -> InstrumentationMode.DISABLE
    }
}

// Paparazzi reports a golden mismatch as a JUnit test failure. Gradle 9's HTML test-report generator hits a
// TestResultsProvider.hasOutput binary incompatibility and crashes the task before the image diff is reported,
// so disable the HTML report. The only failure then is the screenshot mismatch.
tasks.withType<Test>().configureEach {
    reports.html.required = false
}

android {
    namespace = "com.example.ddrepro"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.ddrepro"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.03.01")
    implementation(composeBom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.9.3")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Datadog Compose runtime. Required when composeInstrumentation != DISABLE: the plugin injects references to
    // InstrumentedNavigationViewTrackingEffect / instrumentedDatadog from dd-sdk-android-compose.
    implementation("com.datadoghq:dd-sdk-android-rum:3.10.0")
    implementation("com.datadoghq:dd-sdk-android-compose:3.10.0")
    // Present so the navigation-view-tracking instrumentation activates fully (no "NavHostController not found").
    implementation("androidx.navigation:navigation-compose:2.9.7")

    testImplementation("junit:junit:4.13.2")
}
