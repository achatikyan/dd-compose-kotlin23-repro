package com.example.ddrepro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme

/**
 * Hosts [ReproScreen] so the bug can be observed on a real device/emulator, not only in Paparazzi.
 *
 * Install an AUTO-instrumented build and the red squares are missing (the rows collapse):
 *   ./gradlew :app:installDebug -Pdatadog.compose=auto
 * Install the clean build and each row shows a 40dp red square:
 *   ./gradlew :app:installDebug
 *
 * The corruption is on the first composition frame; there is no state change to trigger a recomposition, so the
 * squares stay collapsed at runtime.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                ReproScreen()
            }
        }
    }
}
