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
 * directly; they use the semantic token properties in Color.kt, which resolve
 * against [LocalAppColors] and therefore follow the active theme.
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
