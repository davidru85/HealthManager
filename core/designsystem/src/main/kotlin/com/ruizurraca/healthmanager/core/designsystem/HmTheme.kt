package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview

/**
 * DESIGN §3.7 and §14.1 as values: every one of Material's colour roles, for both themes. It is a plain
 * object with no Compose in it so the mapping can be asserted role by role in a JVM test. Hierarchy is
 * carried by the four surface tones, so every role that used to point at the single `surface` points at
 * the tone DESIGN §14.1 assigns it.
 *
 * The fixed roles (`primaryFixed`…) are not in the design table; they take the matching container,
 * outline and text values, because the design has no fixed-tone variants to copy.
 */
object HmColorRoles {
    val dark: ColorScheme =
        darkColorScheme(
            primary = HmDarkColors.primary,
            onPrimary = HmDarkColors.background,
            primaryContainer = HmDarkColors.surfaceHeroStart,
            onPrimaryContainer = HmDarkColors.onSurface,
            inversePrimary = HmLightColors.primary,
            secondary = HmDarkColors.primary,
            onSecondary = HmDarkColors.background,
            secondaryContainer = HmDarkColors.control,
            onSecondaryContainer = HmDarkColors.onSurface,
            tertiary = HmDarkColors.eyebrow,
            onTertiary = HmDarkColors.background,
            tertiaryContainer = HmDarkColors.surfaceHeroStart,
            onTertiaryContainer = HmDarkColors.onSurface,
            background = HmDarkColors.background,
            onBackground = HmDarkColors.onSurface,
            surface = HmDarkColors.background,
            onSurface = HmDarkColors.onSurface,
            surfaceVariant = HmDarkColors.inner,
            onSurfaceVariant = HmDarkColors.onSurfaceVariant,
            surfaceTint = HmDarkColors.background,
            inverseSurface = HmLightColors.card,
            inverseOnSurface = HmLightColors.onSurface,
            error = HmDarkColors.error,
            onError = HmDarkColors.onError,
            errorContainer = HmDarkColors.error,
            onErrorContainer = HmDarkColors.onError,
            outline = HmDarkColors.outline,
            outlineVariant = HmDarkColors.outline,
            scrim = HmDarkColors.background,
            surfaceBright = HmDarkColors.card,
            surfaceDim = HmDarkColors.background,
            surfaceContainer = HmDarkColors.inner,
            surfaceContainerHigh = HmDarkColors.control,
            surfaceContainerHighest = HmDarkColors.control,
            surfaceContainerLow = HmDarkColors.card,
            surfaceContainerLowest = HmDarkColors.card,
            primaryFixed = HmDarkColors.surfaceHeroStart,
            primaryFixedDim = HmDarkColors.outline,
            onPrimaryFixed = HmDarkColors.onSurface,
            onPrimaryFixedVariant = HmDarkColors.onSurfaceVariant,
            secondaryFixed = HmDarkColors.outline,
            secondaryFixedDim = HmDarkColors.outline,
            onSecondaryFixed = HmDarkColors.onSurface,
            onSecondaryFixedVariant = HmDarkColors.onSurfaceVariant,
            tertiaryFixed = HmDarkColors.surfaceHeroStart,
            tertiaryFixedDim = HmDarkColors.outline,
            onTertiaryFixed = HmDarkColors.onSurface,
            onTertiaryFixedVariant = HmDarkColors.onSurfaceVariant,
        )

    val light: ColorScheme =
        lightColorScheme(
            primary = HmLightColors.primary,
            onPrimary = Color.White,
            primaryContainer = HmLightColors.surfaceHeroStart,
            onPrimaryContainer = HmLightColors.onSurface,
            inversePrimary = HmDarkColors.primary,
            secondary = HmLightColors.primary,
            onSecondary = Color.White,
            secondaryContainer = HmLightColors.control,
            onSecondaryContainer = HmLightColors.onSurface,
            tertiary = HmLightColors.eyebrow,
            onTertiary = Color.White,
            tertiaryContainer = HmLightColors.surfaceHeroStart,
            onTertiaryContainer = HmLightColors.onSurface,
            background = HmLightColors.background,
            onBackground = HmLightColors.onSurface,
            surface = HmLightColors.background,
            onSurface = HmLightColors.onSurface,
            surfaceVariant = HmLightColors.inner,
            onSurfaceVariant = HmLightColors.onSurfaceVariant,
            surfaceTint = HmLightColors.background,
            inverseSurface = HmDarkColors.card,
            inverseOnSurface = HmDarkColors.onSurface,
            error = HmLightColors.error,
            onError = HmLightColors.onError,
            errorContainer = HmLightColors.error,
            onErrorContainer = HmLightColors.onError,
            outline = HmLightColors.outline,
            outlineVariant = HmLightColors.outline,
            scrim = HmLightColors.background,
            surfaceBright = HmLightColors.card,
            surfaceDim = HmLightColors.background,
            surfaceContainer = HmLightColors.inner,
            surfaceContainerHigh = HmLightColors.control,
            surfaceContainerHighest = HmLightColors.control,
            surfaceContainerLow = HmLightColors.card,
            surfaceContainerLowest = HmLightColors.card,
            primaryFixed = HmLightColors.surfaceHeroStart,
            primaryFixedDim = HmLightColors.outline,
            onPrimaryFixed = HmLightColors.onSurface,
            onPrimaryFixedVariant = HmLightColors.onSurfaceVariant,
            secondaryFixed = HmLightColors.outline,
            secondaryFixedDim = HmLightColors.outline,
            onSecondaryFixed = HmLightColors.onSurface,
            onSecondaryFixedVariant = HmLightColors.onSurfaceVariant,
            tertiaryFixed = HmLightColors.surfaceHeroStart,
            tertiaryFixedDim = HmLightColors.outline,
            onTertiaryFixed = HmLightColors.onSurface,
            onTertiaryFixedVariant = HmLightColors.onSurfaceVariant,
        )

    /**
     * Dynamic colour replaces the seven roles DESIGN §3.7 names and nothing else: the six type
     * accents and the measured palette stay fixed, so each data type keeps its identity whatever the
     * wallpaper is.
     */
    fun withDynamic(
        base: ColorScheme,
        wallpaper: ColorScheme,
    ): ColorScheme =
        base.copy(
            primary = wallpaper.primary,
            onPrimary = wallpaper.onPrimary,
            primaryContainer = wallpaper.primaryContainer,
            onPrimaryContainer = wallpaper.onPrimaryContainer,
            secondary = wallpaper.secondary,
            onSecondary = wallpaper.onSecondary,
            inversePrimary = wallpaper.inversePrimary,
        )
}

/**
 * The colours Material has no role for: `warning`, the six type accents and the four sleep-stage
 * shades (DESIGN §3.3). They follow the `darkTheme` passed to [HmTheme], not a second
 * `isSystemInDarkTheme()`: that second read was why a dark preview rendered light accents and several
 * "dark" previews rendered light.
 */
@Immutable
data class HmExtendedColors(
    val warning: Color,
    val onWarning: Color,
    val eyebrow: Color,
    val accents: Map<AccentKey, Color>,
    val stages: HmStageColors,
    /** Which palette this is: the icon badge's fill alpha differs between the two (DESIGN §3.3). */
    val dark: Boolean,
) {
    fun accent(key: AccentKey): Color = accents.getValue(key)

    companion object {
        val dark =
            HmExtendedColors(
                warning = HmDarkColors.warning,
                onWarning = HmDarkColors.onWarning,
                eyebrow = HmDarkColors.eyebrow,
                accents = AccentKey.entries.associateWith(HmAccents::dark),
                stages = HmStages.dark,
                dark = true,
            )

        val light =
            HmExtendedColors(
                warning = HmLightColors.warning,
                onWarning = HmLightColors.onWarning,
                eyebrow = HmLightColors.eyebrow,
                accents = AccentKey.entries.associateWith(HmAccents::light),
                stages = HmStages.light,
                dark = false,
            )
    }
}

/**
 * Light by default rather than absent: a composable rendered outside [HmTheme] (a preview of a single
 * card, a screenshot test) keeps the design's light accents instead of crashing.
 */
val LocalHmExtendedColors = staticCompositionLocalOf { HmExtendedColors.light }

/**
 * The single theme source (ADR-021, ADR-036). It follows the system setting; there is no in-app override.
 * The theme is `MaterialExpressiveTheme` with `MotionScheme.expressive()` (DESIGN §14.5).
 *
 * Dynamic colour (Material You, ADR-021) is on, and the caller can turn it off for a deterministic
 * test or preview. It replaces only the seven roles [HmColorRoles.withDynamic] names.
 */
@Composable
fun HmTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val static = if (darkTheme) HmColorRoles.dark else HmColorRoles.light
    val colors =
        if (dynamicColor) {
            // minSdk is 34, so Material You (API 31) is always available: no version branch to keep
            // alive, and no path in which dynamic colour is silently off on a supported device.
            val context = LocalContext.current
            val wallpaper = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            remember(static, wallpaper) { HmColorRoles.withDynamic(static, wallpaper) }
        } else {
            static
        }
    val extended = if (darkTheme) HmExtendedColors.dark else HmExtendedColors.light
    androidx.compose.runtime.CompositionLocalProvider(LocalHmExtendedColors provides extended) {
        // DESIGN §14.5 / ADR-036: the expressive motion scheme is the theme's, not each animation's.
        // Compose scales every spring by the system animator scale, so "remove animations" still stops
        // them without a branch of our own.
        MaterialExpressiveTheme(
            colorScheme = colors,
            motionScheme = MotionScheme.expressive(),
            shapes = HmShapes.material,
            typography = HmType.typography(),
            content = content,
        )
    }
}

/**
 * The accent for [key] on the **current** theme.
 *
 * Every card used to call `HmAccents.dark(...)` unconditionally, so the light theme drew the dark
 * palette's pale accents on white. Reading the theme's own extended colours is what makes a dark
 * preview dark.
 */
@Composable
@ReadOnlyComposable
fun hmAccent(key: AccentKey): Color = LocalHmExtendedColors.current.accent(key)

/** The theme itself, shown as a token board: the only way to see a palette without a screen. */
@Preview(name = "Tokens, light", showBackground = true)
@Composable
private fun HmThemeLightPreview() = TokenBoard(dark = false)

@Preview(name = "Tokens, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HmThemeDarkPreview() = TokenBoard(dark = true)

@Composable
private fun TokenBoard(dark: Boolean) {
    HmTheme(darkTheme = dark, dynamicColor = false) {
        androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.background) {
            androidx.compose.foundation.layout.Column {
                androidx.compose.material3.Text(
                    text = "Health Manager",
                    style = HmType.title,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                androidx.compose.material3.Text(
                    text = "STEPS",
                    style = HmType.eyebrow,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                androidx.compose.material3.Text(
                    text = "8,432 steps",
                    style = HmType.heroValue,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                androidx.compose.material3.Text(
                    text = "Not synced yet",
                    style = HmType.caption,
                    color = LocalHmExtendedColors.current.warning,
                )
            }
        }
    }
}
