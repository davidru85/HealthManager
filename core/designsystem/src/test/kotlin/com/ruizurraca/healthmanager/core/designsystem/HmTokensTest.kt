package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Test
import kotlin.test.assertEquals

/**
 * The tokens are copied from docs/DESIGN.md, which measured them; a transposed digit is invisible in
 * review and visible to the user, so the values are pinned against the document.
 */
class HmTokensTest {
    @Test
    fun `given the dark palette then every value matches the design`() {
        assertEquals(Color(0xFF141210), HmDarkColors.background)
        assertEquals(Color(0xFF211E1A), HmDarkColors.card)
        assertEquals(Color(0xFF2B2722), HmDarkColors.inner)
        assertEquals(Color(0xFF37322B), HmDarkColors.control)
        assertEquals(Color(0xFF2C2619), HmDarkColors.surfaceHeroStart)
        assertEquals(Color(0xFF3A352F), HmDarkColors.outline)
        assertEquals(Color(0xFFF4F0EA), HmDarkColors.onSurface)
        assertEquals(Color(0xFFB5ADA3), HmDarkColors.onSurfaceVariant)
        assertEquals(Color(0xFFD9B26F), HmDarkColors.eyebrow)
        assertEquals(Color(0xFFD9B26F), HmDarkColors.primary)
        assertEquals(Color(0xFFFBBF24), HmDarkColors.warning)
        assertEquals(Color(0xFF3B2A00), HmDarkColors.onWarning)
        assertEquals(Color(0xFFF2B8B5), HmDarkColors.error)
        assertEquals(Color(0xFF601410), HmDarkColors.onError)
    }

    @Test
    fun `given the light palette then every value matches the design`() {
        assertEquals(Color(0xFFF3ECE1), HmLightColors.background)
        assertEquals(Color(0xFFFFFCF8), HmLightColors.card)
        assertEquals(Color(0xFFF6F0E6), HmLightColors.inner)
        assertEquals(Color(0xFFF1E9DC), HmLightColors.control)
        assertEquals(Color(0xFFF1EADB), HmLightColors.surfaceHeroStart)
        assertEquals(Color(0xFFE9E2D8), HmLightColors.outline)
        assertEquals(Color(0xFF1C1917), HmLightColors.onSurface)
        assertEquals(Color(0xFF655E56), HmLightColors.onSurfaceVariant)
        assertEquals(Color(0xFF7A5F1C), HmLightColors.eyebrow)
        assertEquals(Color(0xFF7A5F1C), HmLightColors.primary)
        assertEquals(Color(0xFF8A5300), HmLightColors.warning)
        assertEquals(Color(0xFFFFFFFF), HmLightColors.onWarning)
        assertEquals(Color(0xFFB3261E), HmLightColors.error)
        assertEquals(Color(0xFFFFFFFF), HmLightColors.onError)
    }

    @Test
    fun `given each accent key then its colour differs from every other key`() {
        val dark = AccentKey.entries.map { HmAccents.dark(it) }
        val light = AccentKey.entries.map { HmAccents.light(it) }

        assertEquals(AccentKey.entries.size, dark.distinct().size)
        assertEquals(AccentKey.entries.size, light.distinct().size)
    }

    @Test
    fun `given the accents then they match the design table`() {
        assertEquals(Color(0xFF38BDF8), HmAccents.dark(AccentKey.STEPS))
        assertEquals(Color(0xFFF87171), HmAccents.dark(AccentKey.HEART_RATE))
        assertEquals(Color(0xFF9C9DFA), HmAccents.dark(AccentKey.SLEEP))
        assertEquals(Color(0xFF34D399), HmAccents.dark(AccentKey.WEIGHT))
        assertEquals(Color(0xFFFBBF24), HmAccents.dark(AccentKey.CALORIES))
        assertEquals(Color(0xFFF472B6), HmAccents.dark(AccentKey.EXERCISE))
        assertEquals(Color(0xFF0369A1), HmAccents.light(AccentKey.STEPS))
        assertEquals(Color(0xFFC81E1E), HmAccents.light(AccentKey.HEART_RATE))
        assertEquals(Color(0xFF4F46E5), HmAccents.light(AccentKey.SLEEP))
        assertEquals(Color(0xFF047857), HmAccents.light(AccentKey.WEIGHT))
        assertEquals(Color(0xFFA94E08), HmAccents.light(AccentKey.CALORIES))
        assertEquals(Color(0xFFBE185D), HmAccents.light(AccentKey.EXERCISE))
    }

    @Test
    fun `given the sleep stages then the four shades match the design table`() {
        assertEquals(Color(0xFFDAD8FF), HmStages.dark.awake)
        assertEquals(Color(0xFFB4B2FC), HmStages.dark.rem)
        assertEquals(Color(0xFF8E8CF7), HmStages.dark.light)
        assertEquals(Color(0xFF6A64E0), HmStages.dark.deep)
        assertEquals(Color(0xFF8A84E4), HmStages.light.awake)
        assertEquals(Color(0xFF7069E0), HmStages.light.rem)
        assertEquals(Color(0xFF544CD6), HmStages.light.light)
        assertEquals(Color(0xFF332AA0), HmStages.light.deep)
    }

    @Test
    fun `given a type accent then the derived tints keep the design alpha`() {
        // DESIGN §14.1: 12 % hero start, 6 % hero end, 14 % badge fill, and the two chip alphas.
        assertEquals(0.12f, HmAccents.HERO_WASH_ALPHA_START)
        assertEquals(0.06f, HmAccents.HERO_WASH_ALPHA_END)
        assertEquals(0.14f, HmAccents.BADGE_FILL_ALPHA)
        assertEquals(0.10f, HmAccents.STATUS_CHIP_ALPHA_LIGHT)
        assertEquals(0.16f, HmAccents.STATUS_CHIP_ALPHA_DARK)
    }

    @Test
    fun `given the grid then spacing follows the eight dp rhythm`() {
        // `Dp` values, not `Int` + `.dp` at each call site: DESIGN §3.5 says the token carries the unit.
        assertEquals(8.dp, HmSpacing.grid)
        assertEquals(4.dp, HmSpacing.halfStep)
        assertEquals(20.dp, HmSpacing.screenMargin)
        assertEquals(12.dp, HmSpacing.cardGap)
        assertEquals(16.dp, HmSpacing.sectionGap)
        assertEquals(18.dp, HmSpacing.cardPadding)
        assertEquals(40.dp, HmShape.iconBadgeSize)
        assertEquals(1.dp, HmShape.cardBorder)
        assertEquals(48.dp, HmShape.roundButtonSize)
        assertEquals(48.dp, HmShape.minTouchTarget)
    }

    @Test
    fun `given the chart heights then each chart keeps its own`() {
        assertEquals(64.dp, HmShape.chartHeightHero)
        assertEquals(160.dp, HmShape.chartHeightTrend)
        assertEquals(170.dp, HmShape.chartHeightBars)
        assertEquals(200.dp, HmShape.chartHeightHourly)
    }

    /** DESIGN §14.3: the ten-step scale, eight of them Material roles plus `full` and `none`. */
    @Test
    fun `given the shape scale then it has the ten steps`() {
        assertEquals(RoundedCornerShape(4.dp), HmShapes.extraSmall)
        assertEquals(RoundedCornerShape(8.dp), HmShapes.small)
        assertEquals(RoundedCornerShape(12.dp), HmShapes.medium)
        assertEquals(RoundedCornerShape(16.dp), HmShapes.large)
        assertEquals(RoundedCornerShape(20.dp), HmShapes.largeIncreased)
        assertEquals(RoundedCornerShape(28.dp), HmShapes.extraLarge)
        assertEquals(RoundedCornerShape(32.dp), HmShapes.extraLargeIncreased)
        assertEquals(RoundedCornerShape(48.dp), HmShapes.extraExtraLarge)
    }

    /** DESIGN §14.3: the two component corners and the progress size are deliberately off the scale. */
    @Test
    fun `given the component tokens then they match the design`() {
        assertEquals(14.dp, HmShape.iconBadgeCorner)
        assertEquals(24.dp, HmShape.groupOuterCorner)
        assertEquals(24.dp, HmShape.progressSize)
        assertEquals(22.dp, HmSpacing.heroPadding)
        assertEquals(3.dp, HmSpacing.groupGap)
        assertEquals(0.dp, HmElevation.flat)
    }

    @Test
    fun `given the type scale then the serif carries the title and the values`() {
        assertEquals(FontFamily.SansSerif, HmType.eyebrow.fontFamily)
        assertEquals(11.sp, HmType.eyebrow.fontSize)
        assertEquals(FontWeight.SemiBold, HmType.eyebrow.fontWeight)
        assertEquals(1.2.sp, HmType.eyebrow.letterSpacing)

        assertEquals(FontFamily.Serif, HmType.title.fontFamily)
        assertEquals(32.sp, HmType.title.fontSize)
        assertEquals(FontWeight.Bold, HmType.title.fontWeight)

        assertEquals(FontFamily.Serif, HmType.heroValue.fontFamily)
        assertEquals(52.sp, HmType.heroValue.fontSize)
        assertEquals(FontWeight.Bold, HmType.heroValue.fontWeight)
        assertEquals("lnum, tnum", HmType.heroValue.fontFeatureSettings)

        assertEquals(FontFamily.Serif, HmType.cardValue.fontFamily)
        assertEquals(32.sp, HmType.cardValue.fontSize)
        assertEquals(FontWeight.Bold, HmType.cardValue.fontWeight)
        assertEquals("lnum, tnum", HmType.cardValue.fontFeatureSettings)
    }

    @Test
    fun `given the type scale then the sans styles carry the rest`() {
        assertEquals(FontFamily.SansSerif, HmType.listValue.fontFamily)
        assertEquals(22.sp, HmType.listValue.fontSize)
        assertEquals(FontWeight.Bold, HmType.listValue.fontWeight)
        assertEquals("tnum", HmType.listValue.fontFeatureSettings)

        assertEquals(FontFamily.SansSerif, HmType.statValue.fontFamily)
        assertEquals(16.sp, HmType.statValue.fontSize)
        assertEquals("tnum", HmType.statValue.fontFeatureSettings)

        assertEquals(13.sp, HmType.rowLabel.fontSize)
        assertEquals(FontWeight.SemiBold, HmType.rowLabel.fontWeight)
        assertEquals(13.sp, HmType.caption.fontSize)
        assertEquals(16.sp, HmType.body.fontSize)
        assertEquals(14.sp, HmType.unit.fontSize)
        assertEquals(11.sp, HmType.cardLabel.fontSize)
        assertEquals(FontWeight.Bold, HmType.cardLabel.fontWeight)
        assertEquals(0.8.sp, HmType.cardLabel.letterSpacing)

        // §14.2: the new button label, sans 14 sp SemiBold.
        assertEquals(FontFamily.SansSerif, HmType.buttonLabel.fontFamily)
        assertEquals(14.sp, HmType.buttonLabel.fontSize)
        assertEquals(FontWeight.SemiBold, HmType.buttonLabel.fontWeight)
    }
}
