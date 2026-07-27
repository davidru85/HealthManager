package com.ruizurraca.healthmanager.ui.theme

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

/**
 * Renders every annotated preview twice: once in Alabaster & Bronze (light) and once
 * in Obsidian & Champagne (dark).
 *
 * The `uiMode` drives [androidx.compose.foundation.isSystemInDarkTheme], which is what
 * [HealthManagerTheme] reads by default — so a preview only needs to wrap its content
 * in [ThemedPreview] for both panes to pick up the right palette.
 */
@Preview(
    name = "Light",
    group = "themes",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Preview(
    name = "Dark",
    group = "themes",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
annotation class LightDarkPreview

/**
 * Wraps preview content in the app theme and paints the themed background behind it,
 * so a preview pane looks like the real screen rather than a transparent cut-out.
 */
@Composable
fun ThemedPreview(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    HealthManagerTheme {
        Box(modifier = modifier.background(SurfacePrimary)) {
            content()
        }
    }
}
