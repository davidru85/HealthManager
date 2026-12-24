package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.ruizurraca.healthmanager.core.designsystem.HmDarkColors
import com.ruizurraca.healthmanager.core.designsystem.HmExtendedColors
import com.ruizurraca.healthmanager.core.designsystem.HmLightColors
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.LocalHmExtendedColors
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

/**
 * DESIGN §3.9 and §11.1: on `main` the lists and details drew on no surface at all, so in the dark theme
 * the back and refresh icons and every unstyled text fell back to black on a near-black background.
 * The frame also painted a stale line in the error colour, had unfilled skeleton bars, and the disabled
 * AI pill drew its label as `surface` at 55 % alpha — invisible, not merely quiet.
 *
 * The assertion is on the resolved tones rather than on pixels: a capture under Robolectric comes back
 * transparent, so a screenshot here would pass whatever the colours were.
 */
@RunWith(RobolectricTestRunner::class)
class MetricsTonesTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun capture(): MetricsToneSnapshot {
        var snapshot: MetricsToneSnapshot? = null
        composeRule.setContent {
            HmTheme(darkTheme = true, dynamicColor = false) {
                val scheme = MaterialTheme.colorScheme
                val extended = LocalHmExtendedColors.current
                snapshot =
                    MetricsToneSnapshot(
                        screen = MetricsTones.screenBackground(scheme),
                        content = MetricsTones.screenContent(scheme),
                        skeletonBar = MetricsTones.skeletonBar(scheme),
                        skeletonCard = MetricsTones.skeletonCard(scheme),
                        pillFill = MetricsTones.aiPillFill(scheme),
                        pillBorder = MetricsTones.aiPillBorder(scheme),
                        pillContent = MetricsTones.aiPillContent(scheme),
                        stale = MetricsTones.staleFreshness(extended),
                        fresh = MetricsTones.freshFreshness(scheme),
                    )
            }
        }
        composeRule.waitForIdle()
        return requireNotNull(snapshot)
    }

    private data class MetricsToneSnapshot(
        val screen: androidx.compose.ui.graphics.Color,
        val content: androidx.compose.ui.graphics.Color,
        val skeletonBar: androidx.compose.ui.graphics.Color,
        val skeletonCard: androidx.compose.ui.graphics.Color,
        val pillFill: androidx.compose.ui.graphics.Color,
        val pillBorder: androidx.compose.ui.graphics.Color,
        val pillContent: androidx.compose.ui.graphics.Color,
        val stale: androidx.compose.ui.graphics.Color,
        val fresh: androidx.compose.ui.graphics.Color,
    )

    @Test
    fun `given the dark theme then a screen draws the design background and content colour`() {
        val tones = capture()

        assertEquals(HmDarkColors.background, tones.screen)
        assertEquals(HmDarkColors.onSurface, tones.content)
    }

    @Test
    fun `given a skeleton then its bars are filled with the outline token`() {
        val tones = capture()

        // An unfilled Box draws nothing: the loading state was structurally present and visually absent.
        assertEquals(HmDarkColors.outline, tones.skeletonBar)
        assertEquals(HmDarkColors.surface, tones.skeletonCard)
    }

    @Test
    fun `given the AI pill then its content is a visible colour at full opacity`() {
        val tones = capture()

        assertEquals(HmDarkColors.surface, tones.pillFill)
        assertEquals(HmDarkColors.outline, tones.pillBorder)
        assertEquals(HmDarkColors.onSurfaceVariant, tones.pillContent)
        assertEquals(1f, tones.pillContent.alpha)
    }

    @Test
    fun `given stale then the line is the warning token and fresh is the neutral one`() {
        val tones = capture()

        assertEquals(HmExtendedColors.dark.warning, tones.stale)
        assertEquals(HmDarkColors.warning, tones.stale)
        assertEquals(HmDarkColors.onSurfaceVariant, tones.fresh)
        // Not the error token: old data is not a failure, and the two are different colours on purpose.
        assertEquals(false, tones.stale == HmDarkColors.error)
        assertEquals(false, tones.stale == HmLightColors.warning)
    }
}
