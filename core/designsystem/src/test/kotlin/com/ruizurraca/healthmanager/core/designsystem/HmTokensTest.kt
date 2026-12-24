package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.Test
import kotlin.test.assertEquals

/**
 * The tokens are copied from docs/DESIGN.md, which measured them; a transposed digit is invisible in
 * review and visible to the user, so the values are pinned against the document.
 */
class HmTokensTest {
    @Test
    fun `given the dark palette then every value matches the design`() {
        assertEquals(Color(0xFF0A0B12), HmDarkColors.background)
        assertEquals(Color(0xFF161824), HmDarkColors.surface)
        assertEquals(Color(0xFF101826), HmDarkColors.surfaceHeroStart)
        assertEquals(Color(0xFF0E1420), HmDarkColors.surfaceHeroEnd)
        assertEquals(Color(0xFF262A3A), HmDarkColors.outline)
        assertEquals(Color(0xFFF2F3F7), HmDarkColors.onSurface)
        assertEquals(Color(0xFFA4A9BA), HmDarkColors.onSurfaceVariant)
        assertEquals(Color(0xFFD9B26F), HmDarkColors.eyebrow)
        assertEquals(Color(0xFF8ECAE6), HmDarkColors.primary)
        assertEquals(Color(0xFFFBBF24), HmDarkColors.warning)
        assertEquals(Color(0xFF3B2A00), HmDarkColors.onWarning)
        assertEquals(Color(0xFFF2B8B5), HmDarkColors.error)
        assertEquals(Color(0xFF601410), HmDarkColors.onError)
    }

    @Test
    fun `given the light palette then every value matches the design`() {
        assertEquals(Color(0xFFF6F5F1), HmLightColors.background)
        assertEquals(Color(0xFFFFFFFF), HmLightColors.surface)
        assertEquals(Color(0xFFF0F7FB), HmLightColors.surfaceHeroStart)
        assertEquals(Color(0xFFE8F2F8), HmLightColors.surfaceHeroEnd)
        assertEquals(Color(0xFFE3E0D8), HmLightColors.outline)
        assertEquals(Color(0xFF14151C), HmLightColors.onSurface)
        assertEquals(Color(0xFF5B6072), HmLightColors.onSurfaceVariant)
        assertEquals(Color(0xFF8A6416), HmLightColors.eyebrow)
        assertEquals(Color(0xFF0B5E7D), HmLightColors.primary)
        assertEquals(Color(0xFF8A5300), HmLightColors.warning)
        assertEquals(Color(0xFFFFFFFF), HmLightColors.onWarning)
        assertEquals(Color(0xFFB3261E), HmLightColors.error)
        assertEquals(Color(0xFFFFFFFF), HmLightColors.onError)
    }

    @Test
    fun `given each accent key then its colour differs from every other key`() {
        val dark = AccentKey.entries.map { HmAccents.dark(it) }

        assertEquals(AccentKey.entries.size, dark.distinct().size)
    }

    @Test
    fun `given the accents then they match the design table`() {
        assertEquals(Color(0xFF38BDF8), HmAccents.dark(AccentKey.STEPS))
        assertEquals(Color(0xFFF87171), HmAccents.dark(AccentKey.HEART_RATE))
        assertEquals(Color(0xFF8B8CF8), HmAccents.dark(AccentKey.SLEEP))
        assertEquals(Color(0xFF34D399), HmAccents.dark(AccentKey.WEIGHT))
        assertEquals(Color(0xFFFBBF24), HmAccents.dark(AccentKey.CALORIES))
        assertEquals(Color(0xFFF472B6), HmAccents.dark(AccentKey.EXERCISE))
        assertEquals(Color(0xFF0369A1), HmAccents.light(AccentKey.STEPS))
        assertEquals(Color(0xFFDC2626), HmAccents.light(AccentKey.HEART_RATE))
        assertEquals(Color(0xFF4F46E5), HmAccents.light(AccentKey.SLEEP))
        assertEquals(Color(0xFF047857), HmAccents.light(AccentKey.WEIGHT))
        assertEquals(Color(0xFFB45309), HmAccents.light(AccentKey.CALORIES))
        assertEquals(Color(0xFFBE185D), HmAccents.light(AccentKey.EXERCISE))
    }

    @Test
    fun `given a type accent then the derived tints keep the design alpha`() {
        // 30 % border, 16 % badge fill, 45 % badge ring, from the design table.
        assertEquals(0.30f, HmAccents.CARD_BORDER_ALPHA)
        assertEquals(0.16f, HmAccents.BADGE_FILL_ALPHA_DARK)
        assertEquals(0.10f, HmAccents.BADGE_FILL_ALPHA_LIGHT)
        assertEquals(0.45f, HmAccents.BADGE_RING_ALPHA)
    }

    @Test
    fun `given the grid then spacing follows the four dp scale`() {
        // `Dp` values, not `Int` + `.dp` at each call site: DESIGN §3.5 says the token carries the unit.
        assertEquals(4.dp, HmSpacing.grid)
        assertEquals(16.dp, HmSpacing.screenMargin)
        assertEquals(12.dp, HmSpacing.cardGap)
        assertEquals(16.dp, HmSpacing.cardPadding)
        assertEquals(40.dp, HmShape.iconBadgeSize)
        assertEquals(48.dp, HmShape.minTouchTarget)
    }

    @Test
    fun `given the shape scale then the corners are the design radii`() {
        assertEquals(RoundedCornerShape(4.dp), HmShapes.extraSmall)
        assertEquals(RoundedCornerShape(8.dp), HmShapes.small)
        assertEquals(RoundedCornerShape(12.dp), HmShapes.medium)
        assertEquals(RoundedCornerShape(16.dp), HmShapes.large)
        assertEquals(RoundedCornerShape(28.dp), HmShapes.extraLarge)
    }
}
