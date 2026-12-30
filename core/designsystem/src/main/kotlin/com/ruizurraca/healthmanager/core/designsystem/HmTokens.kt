package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The palette from `docs/DESIGN.md` §3.1-3.2 and the four surface tones of §14.1, measured there for
 * WCAG contrast. Values are declared once here; the theme maps them onto Material's roles and nothing
 * else defines a colour.
 *
 * `background` is the screen, `card` what sits on it, `inner` a tinted area inside a card and `control`
 * the buttons and dialogs: hierarchy is the difference between the four, not a border.
 */
object HmDarkColors {
    val background = Color(0xFF141210)
    val card = Color(0xFF211E1A)
    val inner = Color(0xFF2B2722)
    val control = Color(0xFF37322B)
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
    val background = Color(0xFFF3ECE1)
    val card = Color(0xFFFFFCF8)
    val inner = Color(0xFFF6F0E6)
    val control = Color(0xFFF1E9DC)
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
    /**
     * DESIGN §14.1: the hero runs 12 % to 6 %, the badge fills at 14 % with no ring, and the status
     * chip differs per theme (10 % light, 16 % dark) because 14 % would put its text at 4.40:1 on the
     * light card.
     */
    private const val WASH_START_PERCENT = 12
    private const val WASH_END_PERCENT = 6
    private const val BADGE_PERCENT = 14
    private const val CHIP_LIGHT_PERCENT = 10
    private const val CHIP_DARK_PERCENT = 16
    private const val PERCENT = 100f

    const val HERO_WASH_ALPHA_START: Float = WASH_START_PERCENT / PERCENT
    const val HERO_WASH_ALPHA_END: Float = WASH_END_PERCENT / PERCENT
    const val BADGE_FILL_ALPHA: Float = BADGE_PERCENT / PERCENT
    const val STATUS_CHIP_ALPHA_LIGHT: Float = CHIP_LIGHT_PERCENT / PERCENT
    const val STATUS_CHIP_ALPHA_DARK: Float = CHIP_DARK_PERCENT / PERCENT

    /** The "Granted" chip's fill alpha for the theme it is drawn in (§14.1). */
    fun statusChipAlpha(dark: Boolean): Float = if (dark) STATUS_CHIP_ALPHA_DARK else STATUS_CHIP_ALPHA_LIGHT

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
     * DESIGN §14.1: one stop of the hero gradient, the accent composited at [alpha] over the card.
     * Pure, so the rule is asserted as two values and not as captured pixels.
     */
    fun wash(
        accent: Color,
        surface: Color,
        alpha: Float,
    ): Color =
        Color(
            red = accent.red * alpha + surface.red * (1 - alpha),
            green = accent.green * alpha + surface.green * (1 - alpha),
            blue = accent.blue * alpha + surface.blue * (1 - alpha),
            alpha = 1f,
        )

    /** DESIGN §14.1: the two stops of the hero gradient, accent 12 % then accent 6 % over the card. */
    fun heroStops(
        accent: Color,
        surface: Color,
    ): List<Color> =
        listOf(
            wash(accent, surface, HERO_WASH_ALPHA_START),
            wash(accent, surface, HERO_WASH_ALPHA_END),
        )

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

    /** §14.4: the hero's padding, deeper than a card's so the gradient has air around the figure. */
    val heroPadding: Dp = 22.dp

    /** §14.4: between the rows of one list group; `cardGap` separates groups. */
    val groupGap: Dp = 3.dp
}

/**
 * §14.4: every card, hero, row, banner and pill is flat; only the snackbar and the dialog float, and
 * they keep the library's own elevation. One object, so no call site writes a `0.dp` or a `3.dp`.
 */
object HmElevation {
    val flat: Dp = 0.dp
    val floating: Dp = 3.dp
}

/**
 * §3.5 and §14.3 sizes that are not corners: icon, badge, touch target, progress, chart plots.
 *
 * Literals that deliberately stay outside this file, each a named `private val`/`const val` beside the
 * drawing it belongs to (§14.3 says chart constants are component constants, not layout tokens):
 * `MetricsHourlyChart` (3 dp bar top, 1 dp hash, 2 dp line), `MetricsTrendChart` (1 dp hash, 2 dp line,
 * 3 dp dot), `MetricsLabeledBarChart` (`LABELED_BAR_MAX` 26 dp, 6 dp bar top), `StepsWeekChart`
 * (`BAR_TOP_RADIUS` 6 dp), `ChartDrawing` (8 dp plot gap, 4 dp dashes), `MetricsStates`
 * (`SKELETON_HEIGHT` 96, `BAR_HEIGHT` 14), `DashboardGridPolicy` (600/840/720 dp breakpoints).
 * P18-06 moves the week strip, the labeled bars and the sleep detail onto their §14.3 radii.
 */
object HmShape {
    val iconBadgeSize: Dp = 40.dp
    val iconSize: Dp = 20.dp
    val cardBorder: Dp = 1.dp
    val roundButtonSize: Dp = 48.dp
    val minTouchTarget: Dp = 48.dp
    val legendSwatch: Dp = 8.dp

    /** §14.3: the badge's corner, deliberately off the ten-step scale. */
    val iconBadgeCorner: Dp = 14.dp

    /** §14.3: a list group's outer corner, off the scale like the badge. */
    val groupOuterCorner: Dp = 24.dp

    /** §14.6: the footer spinner and the sync indicator, one size so the two never differ. */
    val progressSize: Dp = 24.dp
    val chartHeightHero: Dp = 64.dp
    val chartHeightTrend: Dp = 160.dp
    val chartHeightBars: Dp = 170.dp
    val chartHeightHourly: Dp = 200.dp
}

/**
 * §14.3: the ten-step scale as the eight Material roles (`full` is `CircleShape` and `none` is
 * `RectangleShape`, both used as themselves). Cards read `largeIncreased`, heroes
 * `extraLargeIncreased`, and `extraLarge` is the dialog the library already draws, so no call site
 * writes a corner radius.
 */
object HmShapes {
    val extraSmall = RoundedCornerShape(4.dp)
    val small = RoundedCornerShape(8.dp)
    val medium = RoundedCornerShape(12.dp)
    val large = RoundedCornerShape(16.dp)
    val largeIncreased = RoundedCornerShape(20.dp)
    val extraLarge = RoundedCornerShape(28.dp)
    val extraLargeIncreased = RoundedCornerShape(32.dp)
    val extraExtraLarge = RoundedCornerShape(48.dp)

    /** The [Shapes] handed to `MaterialTheme`. */
    val material: Shapes =
        Shapes(
            extraSmall = extraSmall,
            small = small,
            medium = medium,
            large = large,
            extraLarge = extraLarge,
            largeIncreased = largeIncreased,
            extraLargeIncreased = extraLargeIncreased,
            extraExtraLarge = extraExtraLarge,
        )
}
