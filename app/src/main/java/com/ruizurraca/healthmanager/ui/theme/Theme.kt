package com.ruizurraca.healthmanager.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** Obsidian & Champagne. */
private val ObsidianColorScheme = darkColorScheme(
    primary = DarkAppColors.champagneGold,
    onPrimary = DarkAppColors.surfacePrimary,
    primaryContainer = DarkAppColors.surfaceElevated,
    onPrimaryContainer = DarkAppColors.champagneGold,
    background = DarkAppColors.surfacePrimary,
    onBackground = DarkAppColors.onSurface,
    surface = DarkAppColors.surfacePrimary,
    onSurface = DarkAppColors.onSurface,
    surfaceVariant = DarkAppColors.surfaceContainer,
    onSurfaceVariant = DarkAppColors.onSurfaceVariant,
    secondary = DarkAppColors.accentSteps,
    onSecondary = DarkAppColors.surfacePrimary,
    tertiary = DarkAppColors.accentSleep,
    onTertiary = DarkAppColors.surfacePrimary,
    outline = DarkAppColors.hairlineBorder,
    outlineVariant = DarkAppColors.glassBorder
)

/** Alabaster & Bronze. */
private val AlabasterColorScheme = lightColorScheme(
    primary = LightAppColors.champagneGold,
    onPrimary = LightAppColors.surfaceElevated,
    primaryContainer = LightAppColors.surfaceElevated,
    onPrimaryContainer = LightAppColors.champagneGold,
    background = LightAppColors.surfacePrimary,
    onBackground = LightAppColors.onSurface,
    surface = LightAppColors.surfacePrimary,
    onSurface = LightAppColors.onSurface,
    surfaceVariant = LightAppColors.surfaceContainer,
    onSurfaceVariant = LightAppColors.onSurfaceVariant,
    secondary = LightAppColors.accentSteps,
    onSecondary = LightAppColors.surfaceElevated,
    tertiary = LightAppColors.accentSleep,
    onTertiary = LightAppColors.surfaceElevated,
    outline = LightAppColors.hairlineBorder,
    outlineVariant = LightAppColors.glassBorder
)

@Suppress("UnusedParameter")
@Composable
fun HealthManagerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Disable dynamic colors by default to preserve brand identity
    content: @Composable () -> Unit
) {
    val appColors = if (darkTheme) DarkAppColors else LightAppColors
    val colorScheme = if (darkTheme) ObsidianColorScheme else AlabasterColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            // Light bars mean dark icons, which is what the light palette needs.
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    val context = LocalContext.current

    CompositionLocalProvider(LocalAppColors provides appColors) {
        // Expressive motion is applied through Motion.kt rather than
        // MaterialExpressiveTheme: MotionScheme is still internal in material3 1.4.0
        // and only public in the 1.5.0 alphas, which this app does not depend on.
        MaterialTheme(
            colorScheme = colorScheme,
            typography = getAppTypography(context),
            content = content
        )
    }
}
