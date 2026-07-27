package com.ruizurraca.healthmanager.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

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
