package com.example.ddrepro

import androidx.compose.material3.MaterialTheme
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Rule
import org.junit.Test

/**
 * Records/verifies a golden of [ReproScreen].
 *
 * Record the correct golden with instrumentation off:
 *   ./gradlew :app:recordPaparazziDebug
 *
 * Then verify with instrumentation on to see the corruption:
 *   ./gradlew :app:verifyPaparazziDebug -Pdatadog.compose=auto
 *
 * The verify fails: the recorded (DISABLE) golden shows populated text fields, while the AUTO render shows
 * collapsed, empty fields. The failure delta image is written under app/out/failures/.
 */
class ReproPaparazziTest {

    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    @Test
    fun reproScreen() {
        paparazzi.snapshot {
            MaterialTheme {
                ReproScreen()
            }
        }
    }
}
