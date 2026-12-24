package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
    private const val BORDER_PERCENT = 30
    private const val BADGE_DARK_PERCENT = 16
    private const val BADGE_LIGHT_PERCENT = 10
    private const val RING_PERCENT = 45
    private const val PERCENT = 100f

    const val CARD_BORDER_ALPHA: Float = BORDER_PERCENT / PERCENT
    const val BADGE_FILL_ALPHA_DARK: Float = BADGE_DARK_PERCENT / PERCENT
    const val BADGE_FILL_ALPHA_LIGHT: Float = BADGE_LIGHT_PERCENT / PERCENT
    const val BADGE_RING_ALPHA: Float = RING_PERCENT / PERCENT

    fun dark(key: AccentKey): Color =
        when (key) {
            AccentKey.STEPS -> STEPS_DARK
            AccentKey.HEART_RATE -> HEART_DARK
            AccentKey.SLEEP -> SLEEP_DARK
            AccentKey.WEIGHT -> WEIGHT_DARK
            AccentKey.CALORIES -> CALORIES_DARK
            AccentKey.EXERCISE -> EXERCISE_DARK
        }

    fun light(key: AccentKey): Color =
        when (key) {
            AccentKey.STEPS -> STEPS_LIGHT
            AccentKey.HEART_RATE -> HEART_LIGHT
            AccentKey.SLEEP -> SLEEP_LIGHT
            AccentKey.WEIGHT -> WEIGHT_LIGHT
            AccentKey.CALORIES -> CALORIES_LIGHT
            AccentKey.EXERCISE -> EXERCISE_LIGHT
        }

    /** The six accents, named so a value has one home and detekt does not read it as a magic number. */
    internal val STEPS_DARK = Color(0xFF38BDF8)
    internal val HEART_DARK = Color(0xFFF87171)
    internal val SLEEP_DARK = Color(0xFF8B8CF8)
    internal val WEIGHT_DARK = Color(0xFF34D399)
    internal val CALORIES_DARK = Color(0xFFFBBF24)
    internal val EXERCISE_DARK = Color(0xFFF472B6)
    internal val STEPS_LIGHT = Color(0xFF0369A1)
    internal val HEART_LIGHT = Color(0xFFDC2626)
    internal val SLEEP_LIGHT = Color(0xFF4F46E5)
    internal val WEIGHT_LIGHT = Color(0xFF047857)
    internal val CALORIES_LIGHT = Color(0xFFB45309)
    internal val EXERCISE_LIGHT = Color(0xFFBE185D)
}

/**
 * §3.5 spacing, declared as `Dp` so a call site writes `HmSpacing.cardGap`, not `…CARD_GAP.dp`:
 * one conversion, in the token file, where it can be reviewed against the design.
 */
object HmSpacing {
    val grid: Dp = 4.dp
    val screenMargin: Dp = 16.dp
    val cardGap: Dp = 12.dp
    val cardPadding: Dp = 16.dp
}

/** §3.5 sizes that are not corners: icon, badge, border, touch target, chart plot. */
object HmShape {
    val iconBadgeSize: Dp = 40.dp
    val iconSize: Dp = 20.dp
    val cardBorder: Dp = 1.5.dp
    val minTouchTarget: Dp = 48.dp
    val chartHeight: Dp = 64.dp
}

/**
 * §3.8: the five Material shape roles, `extraLarge` the card radius. Cards read
 * `MaterialTheme.shapes.extraLarge`, so a dialog, a sheet or a card cannot drift apart.
 */
object HmShapes {
    val extraSmall = RoundedCornerShape(4.dp)
    val small = RoundedCornerShape(8.dp)
    val medium = RoundedCornerShape(12.dp)
    val large = RoundedCornerShape(16.dp)
    val extraLarge = RoundedCornerShape(28.dp)

    /** The [Shapes] handed to `MaterialTheme`. */
    val material: Shapes =
        Shapes(
            extraSmall = extraSmall,
            small = small,
            medium = medium,
            large = large,
            extraLarge = extraLarge,
        )
}
