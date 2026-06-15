package com.example.ddrepro

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Reproduces issue #575. The trigger is a callee with a NULLABLE `Modifier?` parameter that defaults to null and
 * is consumed internally as `iconModifier ?: <fallback modifier>` (exactly the host project's
 * BottomSheetActionRowWithRadioButton, whose icon uses `iconModifier ?: Modifier.sizeIn(...)`).
 *
 * The Datadog ComposeTagTransformer force-injects `Modifier.datadog(...)` into the *absent* `iconModifier`
 * argument at the call site. That makes `iconModifier` non-null, so the `?:` elvis in the callee no longer falls
 * back to `Modifier.size(...)` — the real sizing modifier is dropped and the icon/box collapses to zero size.
 *
 * DISABLE: each row shows a 40.dp red square. AUTO/ANNOTATION on Kotlin 2.3.x: the square collapses to nothing.
 */
@Composable
fun ReproScreen(modifier: Modifier = Modifier) {
    Surface(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // iconModifier is omitted, so the transform injects Modifier.datadog() into it.
            IconRow(text = "Row one (icon should be a 40dp red square)")
            IconRow(text = "Row two (icon should be a 40dp red square)")
        }
    }
}

/**
 * Minimal analogue of the host project's BottomSheetActionRowWithRadioButton: a nullable `iconModifier`
 * defaulting to null, consumed via `iconModifier ?: <fallback>`.
 */
@Composable
fun IconRow(
    text: String,
    iconModifier: Modifier? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = (iconModifier ?: Modifier.size(40.dp)).background(Color.Red),
        )
        Text(text = text)
    }
}
