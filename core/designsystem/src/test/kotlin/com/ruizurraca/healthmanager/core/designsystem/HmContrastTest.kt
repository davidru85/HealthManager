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
}
