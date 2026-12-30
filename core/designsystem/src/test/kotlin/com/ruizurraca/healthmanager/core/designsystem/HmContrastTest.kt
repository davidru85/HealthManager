package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.ui.graphics.Color
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.test.assertTrue

/**
 * WCAG 2.1 contrast, computed here rather than trusted from the document: the design measured it in
 * P0-09 and re-measured the four surface tones in §14.1, and a token edited without re-measuring would
 * silently drop below the threshold.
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

    /** DESIGN §14.1: every foreground against all four tones, in both themes. */
    @Test
    fun `given the four surface tones then every text colour passes 4_5 to 1`() {
        val darkTones =
            mapOf(
                "background" to HmDarkColors.background,
                "card" to HmDarkColors.card,
                "inner" to HmDarkColors.inner,
                "control" to HmDarkColors.control,
            )
        val lightTones =
            mapOf(
                "background" to HmLightColors.background,
                "card" to HmLightColors.card,
                "inner" to HmLightColors.inner,
                "control" to HmLightColors.control,
            )
        listOf("dark" to darkTones, "light" to lightTones).forEach { (theme, tones) ->
            val foregrounds =
                mapOf(
                    "onSurface" to if (theme == "dark") HmDarkColors.onSurface else HmLightColors.onSurface,
                    "onSurfaceVariant" to
                        if (theme == "dark") HmDarkColors.onSurfaceVariant else HmLightColors.onSurfaceVariant,
                    "eyebrow" to if (theme == "dark") HmDarkColors.eyebrow else HmLightColors.eyebrow,
                    "warning" to if (theme == "dark") HmDarkColors.warning else HmLightColors.warning,
                    "error" to if (theme == "dark") HmDarkColors.error else HmLightColors.error,
                ) +
                    AccentKey.entries.associate { key ->
                        key.name.lowercase() to
                            if (theme == "dark") HmAccents.dark(key) else HmAccents.light(key)
                    }
            tones.forEach { (tone, background) ->
                foregrounds.forEach { (name, foreground) ->
                    assertBody(foreground, background, "$theme $name/$tone")
                }
            }
        }
    }

    @Test
    fun `given the dark theme then body text and captions pass 4_5 to 1`() {
        assertBody(HmDarkColors.onSurface, HmDarkColors.card, "dark onSurface/card")
        assertBody(HmDarkColors.onSurfaceVariant, HmDarkColors.card, "dark onSurfaceVariant/card")
        assertBody(HmDarkColors.onSurface, HmDarkColors.background, "dark onSurface/background")
        assertBody(HmDarkColors.eyebrow, HmDarkColors.card, "dark eyebrow/card")
        assertBody(HmDarkColors.onWarning, HmDarkColors.warning, "dark onWarning/warning")
        assertBody(HmDarkColors.onError, HmDarkColors.error, "dark onError/error")
    }

    @Test
    fun `given the light theme then body text and captions pass 4_5 to 1`() {
        assertBody(HmLightColors.onSurface, HmLightColors.card, "light onSurface/card")
        assertBody(HmLightColors.onSurfaceVariant, HmLightColors.card, "light onSurfaceVariant/card")
        assertBody(HmLightColors.onSurface, HmLightColors.background, "light onSurface/background")
        assertBody(HmLightColors.eyebrow, HmLightColors.card, "light eyebrow/card")
        assertBody(HmLightColors.onWarning, HmLightColors.warning, "light onWarning/warning")
        assertBody(HmLightColors.onError, HmLightColors.error, "light onError/error")
    }

    @Test
    fun `given the primary role then it passes against its own surface`() {
        assertBody(HmDarkColors.primary, HmDarkColors.background, "dark primary/background")
        assertBody(HmLightColors.primary, HmLightColors.card, "light primary/card")
    }

    @Test
    fun `given the onPrimary pair then it passes over the static primary`() {
        assertBody(HmDarkColors.background, HmDarkColors.primary, "dark onPrimary/primary")
        assertBody(Color.White, HmLightColors.primary, "light onPrimary/primary")
    }

    @Test
    fun `given a stale banner then its text passes over background and card`() {
        assertBody(HmDarkColors.warning, HmDarkColors.background, "dark warning/background")
        assertBody(HmDarkColors.warning, HmDarkColors.card, "dark warning/card")
        assertBody(HmLightColors.warning, HmLightColors.background, "light warning/background")
        assertBody(HmLightColors.warning, HmLightColors.card, "light warning/card")
    }

    /**
     * DESIGN §14.1's last table: each accent on its two composites, the hero at 12 % and the badge at
     * 14 % over `card`. The hero composite carries text, so it needs 4.5:1; the badge carries an icon
     * only, so WCAG's 3:1 for graphical objects applies — which is why heart rate's light badge, at
     * 4.46, appears in the table at all.
     */
    @Test
    fun `given a type accent then it passes over its hero and badge composites`() {
        AccentKey.entries.forEach { key ->
            val dark = HmAccents.dark(key)
            val light = HmAccents.light(key)
            assertBody(dark, HmAccents.wash(dark, HmDarkColors.card, 0.12f), "dark ${key.name}/hero 12%")
            assertGraphic(dark, HmAccents.wash(dark, HmDarkColors.card, 0.14f), "dark ${key.name}/badge 14%")
            assertBody(light, HmAccents.wash(light, HmLightColors.card, 0.12f), "light ${key.name}/hero 12%")
            assertGraphic(light, HmAccents.wash(light, HmLightColors.card, 0.14f), "light ${key.name}/badge 14%")
        }
    }

    @Test
    fun `given the granted chip then its text passes over its fill in both themes`() {
        val lightFill = HmAccents.wash(HmAccents.light(AccentKey.WEIGHT), HmLightColors.card, 0.10f)
        val darkFill = HmAccents.wash(HmAccents.dark(AccentKey.WEIGHT), HmDarkColors.card, 0.16f)

        assertBody(HmAccents.light(AccentKey.WEIGHT), lightFill, "light chip text/fill")
        assertBody(HmAccents.dark(AccentKey.WEIGHT), darkFill, "dark chip text/fill")
    }

    /** Graphical objects: the legend swatches and the stage bars only need 3:1. */
    @Test
    fun `given the sleep stages then each bar reaches three to one over card`() {
        val surfaces = listOf(HmStages.dark to HmDarkColors.card, HmStages.light to HmLightColors.card)
        surfaces.forEach { (stages, surface) ->
            assertGraphic(stages.awake, surface, "awake/surface")
            assertGraphic(stages.rem, surface, "rem/surface")
            assertGraphic(stages.light, surface, "light/surface")
            assertGraphic(stages.deep, surface, "deep/surface")
        }
    }

    private fun assertGraphic(
        foreground: Color,
        background: Color,
        label: String,
    ) {
        val r = ratio(foreground, background)
        assertTrue(r >= 3.0, "$label contrast $r is below 3:1")
    }
}
