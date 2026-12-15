package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * The single theme source (ADR-021). It follows the system setting; there is no in-app override.
 *
 * The palette is mapped onto Material's roles rather than used directly by screens: a screen asks
 * for `MaterialTheme.colorScheme.surface` and gets the token, and a role Material needs that the
 * design does not name falls back to the nearest documented value instead of an arbitrary default.
 */
@Composable
fun HmTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors =
        if (darkTheme) {
            darkColorScheme(
                primary = HmDarkColors.primary,
                onPrimary = HmDarkColors.background,
                background = HmDarkColors.background,
                onBackground = HmDarkColors.onSurface,
                surface = HmDarkColors.surface,
                onSurface = HmDarkColors.onSurface,
                onSurfaceVariant = HmDarkColors.onSurfaceVariant,
                outline = HmDarkColors.outline,
                error = HmDarkColors.error,
                onError = HmDarkColors.onError,
            )
        } else {
            lightColorScheme(
                primary = HmLightColors.primary,
                onPrimary = Color.White,
                background = HmLightColors.background,
                onBackground = HmLightColors.onSurface,
                surface = HmLightColors.surface,
                onSurface = HmLightColors.onSurface,
                onSurfaceVariant = HmLightColors.onSurfaceVariant,
                outline = HmLightColors.outline,
                error = HmLightColors.error,
                onError = HmLightColors.onError,
            )
        }
    MaterialTheme(colorScheme = colors, typography = HmType.typography(), content = content)
}
