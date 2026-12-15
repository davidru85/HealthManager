package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.ui.graphics.Color

/**
 * The palette from `docs/DESIGN.md` §3.1-3.2, measured there for WCAG contrast. Values are declared
 * once here; the theme maps them onto Material's roles and nothing else defines a colour.
 */
object HmDarkColors {
    val background = Color(0xFF0A0B12)
    val surface = Color(0xFF161824)
    val surfaceHeroStart = Color(0xFF101826)
    val surfaceHeroEnd = Color(0xFF0E1420)
    val outline = Color(0xFF262A3A)
    val onSurface = Color(0xFFF2F3F7)
    val onSurfaceVariant = Color(0xFFA4A9BA)
    val eyebrow = Color(0xFFD9B26F)
    val primary = Color(0xFF8ECAE6)
    val warning = Color(0xFFFBBF24)
    val onWarning = Color(0xFF3B2A00)
    val error = Color(0xFFF2B8B5)
    val onError = Color(0xFF601410)
}

object HmLightColors {
    val background = Color(0xFFF6F5F1)
    val surface = Color(0xFFFFFFFF)
    val surfaceHeroStart = Color(0xFFF0F7FB)
    val surfaceHeroEnd = Color(0xFFE8F2F8)
    val outline = Color(0xFFE3E0D8)
    val onSurface = Color(0xFF14151C)
    val onSurfaceVariant = Color(0xFF5B6072)
    val eyebrow = Color(0xFF8A6416)
    val primary = Color(0xFF0B5E7D)
    val warning = Color(0xFF8A5300)
    val onWarning = Color(0xFFFFFFFF)
    val error = Color(0xFFB3261E)
    val onError = Color(0xFFFFFFFF)
}

/**
 * The six fixed accents. A key rather than a domain enum on purpose: `:core:designsystem` must not
 * depend on `:core:model` (docs/ARCHITECTURE.md), and the theme is a value layer, not a domain one.
 */
enum class AccentKey { STEPS, HEART_RATE, SLEEP, WEIGHT, CALORIES, EXERCISE }

object HmAccents {
    /** Card border = accent at 30 % alpha; badge fill 16 % dark / 10 % light; badge ring 45 %. */
    const val cardBorderAlpha: Float = 0.30f
    const val badgeFillAlphaDark: Float = 0.16f
    const val badgeFillAlphaLight: Float = 0.10f
    const val badgeRingAlpha: Float = 0.45f

    fun dark(key: AccentKey): Color =
        when (key) {
            AccentKey.STEPS -> Color(0xFF38BDF8)
            AccentKey.HEART_RATE -> Color(0xFFF87171)
            AccentKey.SLEEP -> Color(0xFF8B8CF8)
            AccentKey.WEIGHT -> Color(0xFF34D399)
            AccentKey.CALORIES -> Color(0xFFFBBF24)
            AccentKey.EXERCISE -> Color(0xFFF472B6)
        }

    fun light(key: AccentKey): Color =
        when (key) {
            AccentKey.STEPS -> Color(0xFF0369A1)
            AccentKey.HEART_RATE -> Color(0xFFDC2626)
            AccentKey.SLEEP -> Color(0xFF4F46E5)
            AccentKey.WEIGHT -> Color(0xFF047857)
            AccentKey.CALORIES -> Color(0xFFB45309)
            AccentKey.EXERCISE -> Color(0xFFBE185D)
        }
}

/** 4 dp grid and the measured spacing from §3.5. */
object HmSpacing {
    const val grid = 4
    const val screenMargin = 16
    const val cardGap = 12
    const val cardPadding = 16
}

/** Shape tokens: a 28 dp card radius, a 40 dp badge and a 48 dp minimum touch target. */
object HmShape {
    const val cardRadius = 28
    const val iconBadgeSize = 40
    const val iconBadgeRing = 1.5f
    const val iconSize = 20
    const val cardBorder = 1.5f
    const val minTouchTarget = 48
}
