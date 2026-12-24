package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.ui.graphics.Color
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.test.assertTrue

/**
 * WCAG 2.1 contrast, computed here rather than trusted from the document: the design measured it in
 * P0-09, and a token edited without re-measuring would silently drop below the threshold.
 */
class HmContrastTest {
    /** Relative luminance as WCAG defines it (sRGB, linearised). */
    private fun luminance(color: Color): Double {
        fun channel(c: Float): Double {
            val v = c.toDouble()
            return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun ratio(
        a: Color,
        b: Color,
    ): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    private fun assertBody(
        foreground: Color,
        background: Color,
        label: String,
    ) {
        val r = ratio(foreground, background)
        assertTrue(r >= 4.5, "$label contrast $r is below 4.5:1")
    }

    @Test
    fun `given the dark theme then body text and captions pass 4_5 to 1`() {
        assertBody(HmDarkColors.onSurface, HmDarkColors.surface, "dark onSurface/surface")
        assertBody(HmDarkColors.onSurfaceVariant, HmDarkColors.surface, "dark onSurfaceVariant/surface")
        assertBody(HmDarkColors.onSurface, HmDarkColors.background, "dark onSurface/background")
        assertBody(HmDarkColors.eyebrow, HmDarkColors.surface, "dark eyebrow/surface")
        assertBody(HmDarkColors.onWarning, HmDarkColors.warning, "dark onWarning/warning")
        assertBody(HmDarkColors.onError, HmDarkColors.error, "dark onError/error")
    }

    @Test
    fun `given the light theme then body text and captions pass 4_5 to 1`() {
        assertBody(HmLightColors.onSurface, HmLightColors.surface, "light onSurface/surface")
        assertBody(HmLightColors.onSurfaceVariant, HmLightColors.surface, "light onSurfaceVariant/surface")
        assertBody(HmLightColors.onSurface, HmLightColors.background, "light onSurface/background")
        assertBody(HmLightColors.eyebrow, HmLightColors.surface, "light eyebrow/surface")
        assertBody(HmLightColors.onWarning, HmLightColors.warning, "light onWarning/warning")
        assertBody(HmLightColors.onError, HmLightColors.error, "light onError/error")
    }

    @Test
    fun `given the primary role then it passes against its own surface`() {
        assertBody(HmDarkColors.primary, HmDarkColors.background, "dark primary/background")
        assertBody(HmLightColors.primary, HmLightColors.surface, "light primary/surface")
    }

    @Test
    fun `given the hero container then its text passes in both themes`() {
        assertBody(HmDarkColors.onSurface, HmDarkColors.surfaceHeroStart, "dark onSurface/hero")
        assertBody(HmDarkColors.onSurfaceVariant, HmDarkColors.surfaceHeroStart, "dark onSurfaceVariant/hero")
        assertBody(HmLightColors.onSurface, HmLightColors.surfaceHeroStart, "light onSurface/hero")
        assertBody(HmLightColors.onSurfaceVariant, HmLightColors.surfaceHeroStart, "light onSurfaceVariant/hero")
    }

    @Test
    fun `given the onPrimary pair then it passes over the static primary`() {
        assertBody(HmDarkColors.background, HmDarkColors.primary, "dark onPrimary/primary")
        assertBody(Color.White, HmLightColors.primary, "light onPrimary/primary")
    }

    @Test
    fun `given a stale banner then its text passes over background and surface`() {
        assertBody(HmDarkColors.warning, HmDarkColors.background, "dark warning/background")
        assertBody(HmDarkColors.warning, HmDarkColors.surface, "dark warning/surface")
        assertBody(HmLightColors.warning, HmLightColors.background, "light warning/background")
        assertBody(HmLightColors.warning, HmLightColors.surface, "light warning/surface")
    }

    @Test
    fun `given an eyebrow then it passes over background and surface`() {
        assertBody(HmDarkColors.eyebrow, HmDarkColors.background, "dark eyebrow/background")
        assertBody(HmLightColors.eyebrow, HmLightColors.background, "light eyebrow/background")
    }

    /**
     * DESIGN §3.2.1 measures each type accent on `surface` and on the hero wash (the accent at 8 %
     * over `surface`). Both are text and both must reach 4.5:1, so the wash is composited here exactly
     * as the hero paints it.
     */
    @Test
    fun `given a type accent then it passes over surface and over the hero wash`() {
        AccentKey.entries.forEach { key ->
            val darkSurface = HmDarkColors.surface
            val lightSurface = HmLightColors.surface
            assertBody(HmAccents.dark(key), darkSurface, "dark ${key.name}/surface")
            assertBody(HmAccents.dark(key), over(HmAccents.dark(key), darkSurface), "dark ${key.name}/wash")
            assertBody(HmAccents.light(key), lightSurface, "light ${key.name}/surface")
            assertBody(HmAccents.light(key), over(HmAccents.light(key), lightSurface), "light ${key.name}/wash")
        }
    }

    /** Graphical objects: the legend swatches and the stage bars only need 3:1. */
    @Test
    fun `given the sleep stages then each bar reaches three to one over surface`() {
        val surfaces = listOf(HmStages.dark to HmDarkColors.surface, HmStages.light to HmLightColors.surface)
        surfaces.forEach { (stages, surface) ->
            assertGraphic(stages.awake, surface, "awake/surface")
            assertGraphic(stages.rem, surface, "rem/surface")
            assertGraphic(stages.light, surface, "light/surface")
            assertGraphic(stages.deep, surface, "deep/surface")
        }
    }

    private fun over(
        foreground: Color,
        background: Color,
    ): Color =
        Color(
            red = foreground.red * HmAccents.HERO_WASH_ALPHA + background.red * (1 - HmAccents.HERO_WASH_ALPHA),
            green = foreground.green * HmAccents.HERO_WASH_ALPHA + background.green * (1 - HmAccents.HERO_WASH_ALPHA),
            blue = foreground.blue * HmAccents.HERO_WASH_ALPHA + background.blue * (1 - HmAccents.HERO_WASH_ALPHA),
        )

    private fun assertGraphic(
        foreground: Color,
        background: Color,
        label: String,
    ) {
        val r = ratio(foreground, background)
        assertTrue(r >= 3.0, "$label contrast $r is below 3:1")
    }
}
