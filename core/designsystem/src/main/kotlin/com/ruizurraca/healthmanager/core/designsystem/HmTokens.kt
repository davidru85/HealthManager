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
    val background = Color(0xFF141210)
    val surface = Color(0xFF1F1C19)
    val surfaceHeroStart = Color(0xFF2C2619)
    val outline = Color(0xFF3A352F)
    val onSurface = Color(0xFFF4F0EA)
    val onSurfaceVariant = Color(0xFFB5ADA3)
    val eyebrow = Color(0xFFD9B26F)
    val primary = Color(0xFFD9B26F)
    val warning = Color(0xFFFBBF24)
    val onWarning = Color(0xFF3B2A00)
    val error = Color(0xFFF2B8B5)
    val onError = Color(0xFF601410)
}

object HmLightColors {
    val background = Color(0xFFF7F3ED)
    val surface = Color(0xFFFFFFFF)
    val surfaceHeroStart = Color(0xFFF1EADB)
    val outline = Color(0xFFE9E2D8)
    val onSurface = Color(0xFF1C1917)
    val onSurfaceVariant = Color(0xFF655E56)
    val eyebrow = Color(0xFF7A5F1C)
    val primary = Color(0xFF7A5F1C)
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
    private const val WASH_PERCENT = 8
    private const val PERCENT = 100f

    const val CARD_BORDER_ALPHA: Float = BORDER_PERCENT / PERCENT
    const val BADGE_FILL_ALPHA_DARK: Float = BADGE_DARK_PERCENT / PERCENT
    const val BADGE_FILL_ALPHA_LIGHT: Float = BADGE_LIGHT_PERCENT / PERCENT
    const val BADGE_RING_ALPHA: Float = RING_PERCENT / PERCENT

    /** The hero wash: the accent composited at 8 % over `surface` (§3.3). */
    const val HERO_WASH_ALPHA: Float = WASH_PERCENT / PERCENT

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

    /**
     * DESIGN §3.3: the hero wash, "top-left `surface` to bottom-right accent composited at 8 % over
     * `surface`". Pure, so the rule is asserted as two values and not as captured pixels.
     */
    fun wash(
        accent: Color,
        surface: Color,
    ): Color =
        Color(
            red = accent.red * HERO_WASH_ALPHA + surface.red * (1 - HERO_WASH_ALPHA),
            green = accent.green * HERO_WASH_ALPHA + surface.green * (1 - HERO_WASH_ALPHA),
            blue = accent.blue * HERO_WASH_ALPHA + surface.blue * (1 - HERO_WASH_ALPHA),
            alpha = 1f,
        )

    /** The two stops of the hero gradient: `surface` first, the [wash] second. */
    fun heroStops(
        accent: Color,
        surface: Color,
    ): List<Color> = listOf(surface, wash(accent, surface))

    /** The six accents, named so a value has one home and detekt does not read it as a magic number. */
    internal val STEPS_DARK = Color(0xFF38BDF8)
    internal val HEART_DARK = Color(0xFFF87171)
    internal val SLEEP_DARK = Color(0xFF9C9DFA)
    internal val WEIGHT_DARK = Color(0xFF34D399)
    internal val CALORIES_DARK = Color(0xFFFBBF24)
    internal val EXERCISE_DARK = Color(0xFFF472B6)
    internal val STEPS_LIGHT = Color(0xFF0369A1)
    internal val HEART_LIGHT = Color(0xFFC81E1E)
    internal val SLEEP_LIGHT = Color(0xFF4F46E5)
    internal val WEIGHT_LIGHT = Color(0xFF047857)
    internal val CALORIES_LIGHT = Color(0xFFA94E08)
    internal val EXERCISE_LIGHT = Color(0xFFBE185D)
}

/**
 * DESIGN §3.3: sleep stages are four shades of the sleep hue, never another type's accent. The
 * feature maps its own stage groups onto these four fields with an exhaustive `when`; this module
 * cannot see the domain enum.
 */
data class HmStageColors(
    val awake: Color,
    val rem: Color,
    val light: Color,
    val deep: Color,
)

object HmStages {
    val dark =
        HmStageColors(
            awake = Color(0xFFDAD8FF),
            rem = Color(0xFFB4B2FC),
            light = Color(0xFF8E8CF7),
            deep = Color(0xFF6A64E0),
        )

    val light =
        HmStageColors(
            awake = Color(0xFF8A84E4),
            rem = Color(0xFF7069E0),
            light = Color(0xFF544CD6),
            deep = Color(0xFF332AA0),
        )
}

/**
 * §3.5 spacing, declared as `Dp` so a call site writes `HmSpacing.cardGap`, not `…CARD_GAP.dp`:
 * one conversion, in the token file, where it can be reviewed against the design.
 */
object HmSpacing {
    /** The 8 dp rhythm and its half step. */
    val grid: Dp = 8.dp
    val halfStep: Dp = 4.dp
    val screenMargin: Dp = 20.dp
    val cardGap: Dp = 12.dp
    val sectionGap: Dp = 16.dp
    val cardPadding: Dp = 18.dp
}

/** §3.5 sizes that are not corners: icon, badge, border, touch target, chart plots. */
object HmShape {
    val iconBadgeSize: Dp = 40.dp
    val iconSize: Dp = 20.dp
    val cardBorder: Dp = 1.dp
    val roundButtonSize: Dp = 48.dp
    val minTouchTarget: Dp = 48.dp
    val legendSwatch: Dp = 8.dp
    val chartHeightHero: Dp = 64.dp
    val chartHeightTrend: Dp = 160.dp
    val chartHeightBars: Dp = 170.dp
    val chartHeightHourly: Dp = 200.dp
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
    val extraLarge = RoundedCornerShape(24.dp)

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
