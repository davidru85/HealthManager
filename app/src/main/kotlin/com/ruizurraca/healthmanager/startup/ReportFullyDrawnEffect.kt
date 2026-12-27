package com.ruizurraca.healthmanager.startup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

/**
 * Reports the activity fully drawn exactly when cached content first reaches the screen (P10-01).
 *
 * The key is the `false`→`true` transition, not the value: a `LaunchedEffect(hasCachedContent)` that
 * fired on every recomposition would report the same first frame many times, and reporting on the
 * initial composition would claim a startup number for a screen that is still loading. There is no
 * timer and no arbitrary delay; the signal comes from the cards that actually rendered rows.
 */
@Composable
fun ReportFullyDrawnEffect(
    hasCachedContent: Boolean,
    onFullyDrawn: () -> Unit,
) {
    LaunchedEffect(hasCachedContent) {
        if (hasCachedContent) onFullyDrawn()
    }
}
