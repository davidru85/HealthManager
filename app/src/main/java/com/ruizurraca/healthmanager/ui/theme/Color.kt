package com.ruizurraca.healthmanager.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Semantic colour palette for the app.
 *
 * Two concrete palettes are provided: [DarkAppColors] ("Obsidian & Champagne") and
 * [LightAppColors] ("Alabaster & Bronze"). Screens never reference the raw palettes
 * directly; they use the token properties declared at the bottom of this file, which
 * resolve against [LocalAppColors] and therefore follow the active theme.
 */
@Immutable
data class AppColors(
    // Surfaces, ordered from the base canvas up to the most elevated container.
    val surfacePrimary: Color,
    val surfaceContainer: Color,
    val surfaceElevated: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val hairlineBorder: Color,
    // Champagne / bronze branding.
    val champagneGold: Color,
    val champagneLight: Color,
    val champagneMuted: Color,
    val aiPrimary: Color,
    // Typography.
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val onSurfaceDisabled: Color,
    // Per-metric accents.
    val accentSteps: Color,
    val accentWeight: Color,
    val accentSleep: Color,
    val accentHeartRate: Color,
    val accentCalories: Color,
    val accentExercise: Color,
    // Status colours for notices and error states.
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val error: Color,
    // Chart furniture: axes, gridlines and the empty state of a bar.
    val chartAxis: Color,
    val chartGrid: Color,
    val chartLabel: Color,
    val chartEmptyBar: Color,
    // Gradient stops.
    val backdropGradientStart: Color,
    val backdropGradientEnd: Color,
    val goldGradientStart: Color,
    val goldGradientEnd: Color,
    /** True for the dark palette; drives system bar icon appearance. */
    val isDark: Boolean
)

/** Obsidian & Champagne — the original luxury dark palette. */
val DarkAppColors = AppColors(
    surfacePrimary = Color(0xFF090A0F),
    surfaceContainer = Color(0xFF12141C),
    surfaceElevated = Color(0xFF181B26),
    glassSurface = Color(0x1A1E2435),
    glassBorder = Color(0x2BFFFFFF),
    hairlineBorder = Color(0x1F94A3B8),

    champagneGold = Color(0xFFE5C590),
    champagneLight = Color(0xFFF3E5AB),
    champagneMuted = Color(0xFF8E7A5A),
    aiPrimary = Color(0xFFD4AF37),

    onSurface = Color(0xFFF8FAFC),
    onSurfaceVariant = Color(0xFF94A3B8),
    onSurfaceDisabled = Color(0xFF475569),

    accentSteps = Color(0xFF38BDF8),
    accentWeight = Color(0xFF34D399),
    accentSleep = Color(0xFF818CF8),
    accentHeartRate = Color(0xFFF87171),
    accentCalories = Color(0xFFFBBF24),
    accentExercise = Color(0xFFF472B6),

    warning = Color(0xFFFBBF24),
    warningContainer = Color(0xFF78350F),
    onWarningContainer = Color(0xFFFDE68A),
    error = Color(0xFFEF4444),

    chartAxis = Color(0xFF334155),
    chartGrid = Color(0xFF334155),
    chartLabel = Color(0xFFA0A0A8),
    chartEmptyBar = Color(0xFF334155),

    backdropGradientStart = Color(0xFF090A0F),
    backdropGradientEnd = Color(0xFF141722),
    goldGradientStart = Color(0xFFE5C590),
    goldGradientEnd = Color(0xFFB89657),

    isDark = true
)

/**
 * Alabaster & Bronze — the light counterpart.
 *
 * The warm ivory canvas keeps the champagne character of the dark theme, while the
 * accents are darkened to 600-level tones so they stay legible as text and thin
 * strokes on a near-white background.
 */
val LightAppColors = AppColors(
    surfacePrimary = Color(0xFFF6F3EE),
    surfaceContainer = Color(0xFFFCFBF9),
    surfaceElevated = Color(0xFFFFFFFF),
    glassSurface = Color(0x0F1E2435),
    glassBorder = Color(0x14101828),
    hairlineBorder = Color(0x2E64748B),

    champagneGold = Color(0xFF9A7526),
    champagneLight = Color(0xFFC9A227),
    champagneMuted = Color(0xFF8A7350),
    aiPrimary = Color(0xFF8C6D12),

    onSurface = Color(0xFF14161C),
    onSurfaceVariant = Color(0xFF5A6472),
    onSurfaceDisabled = Color(0xFF9AA3B0),

    accentSteps = Color(0xFF0284C7),
    accentWeight = Color(0xFF059669),
    accentSleep = Color(0xFF4F46E5),
    accentHeartRate = Color(0xFFDC2626),
    accentCalories = Color(0xFFD97706),
    accentExercise = Color(0xFFDB2777),

    warning = Color(0xFFB45309),
    warningContainer = Color(0xFFFEF3C7),
    onWarningContainer = Color(0xFF78350F),
    error = Color(0xFFDC2626),

    chartAxis = Color(0xFFCBD5E1),
    chartGrid = Color(0xFFE2E8F0),
    chartLabel = Color(0xFF64748B),
    chartEmptyBar = Color(0xFFE2E8F0),

    backdropGradientStart = Color(0xFFFFFFFF),
    backdropGradientEnd = Color(0xFFF1ECE3),
    goldGradientStart = Color(0xFFC9A15A),
    goldGradientEnd = Color(0xFF9A7526),

    isDark = false
)

/**
 * The palette in force for the current subtree. Defaults to dark so that `@Preview`
 * composables that are not wrapped in [HealthManagerTheme] still render sensibly.
 */
val LocalAppColors = staticCompositionLocalOf { DarkAppColors }

// -----------------------------------------------------------------------------
// Semantic tokens.
//
// These keep the original top-level names used throughout the UI, but read from the
// active palette instead of being compile-time constants. They are only usable from
// a composable context; inside a DrawScope or another non-composable lambda, read the
// value into a local first (see the chart components for the pattern).
// -----------------------------------------------------------------------------

val SurfacePrimary: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.surfacePrimary

val SurfaceContainer: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.surfaceContainer

val SurfaceElevated: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.surfaceElevated

val GlassSurface: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.glassSurface

val GlassBorder: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.glassBorder

val HairlineBorder: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.hairlineBorder

val ChampagneGold: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.champagneGold

val ChampagneLight: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.champagneLight

val ChampagneMuted: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.champagneMuted

val AiPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.aiPrimary

val OnSurface: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.onSurface

val OnSurfaceVariant: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.onSurfaceVariant

val OnSurfaceDisabled: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.onSurfaceDisabled

val AccentSteps: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.accentSteps

val AccentWeight: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.accentWeight

val AccentSleep: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.accentSleep

val AccentHeartRate: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.accentHeartRate

val AccentCalories: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.accentCalories

val AccentExercise: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.accentExercise

val Warning: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.warning

val WarningContainer: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.warningContainer

val OnWarningContainer: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.onWarningContainer

val ErrorColor: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.error

val ObsidianGradientStart: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.backdropGradientStart

val ObsidianGradientEnd: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.backdropGradientEnd

val GoldGradientStart: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.goldGradientStart

val GoldGradientEnd: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.goldGradientEnd
