package com.ruizurraca.healthmanager.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val ObsidianColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = SurfacePrimary,
    primaryContainer = SurfaceElevated,
    onPrimaryContainer = ChampagneGold,
    background = SurfacePrimary,
    onBackground = OnSurface,
    surface = SurfacePrimary,
    onSurface = OnSurface,
    surfaceVariant = SurfaceContainer,
    onSurfaceVariant = OnSurfaceVariant,
    secondary = AccentSteps,
    onSecondary = SurfacePrimary,
    tertiary = AccentSleep,
    onTertiary = SurfacePrimary,
    outline = HairlineBorder,
    outlineVariant = GlassBorder
)

@Suppress("UnusedParameter")
@Composable
fun HealthManagerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Disable dynamic colors by default to preserve brand identity
    content: @Composable () -> Unit
) {
    // Force ObsidianColorScheme regardless of system theme
    val colorScheme = ObsidianColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
    }

    val context = LocalContext.current

    MaterialTheme(
        colorScheme = colorScheme,
        typography = getAppTypography(context),
        content = content
    )
}