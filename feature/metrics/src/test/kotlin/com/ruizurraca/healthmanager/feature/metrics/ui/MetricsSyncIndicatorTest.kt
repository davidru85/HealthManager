package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

/** A running sync is one small animated icon, not a bar across the screen. */
@RunWith(RobolectricTestRunner::class)
class MetricsSyncIndicatorTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given a sync in progress then the indicator is a small square icon`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            HmTheme {
                MetricsScreen(
                    eyebrow = "Last 30 days",
                    title = "Steps",
                    onBack = {},
                    progress = true,
                ) {}
            }
        }

        val bounds = composeRule.onNodeWithTag("metrics.progress").getUnclippedBoundsInRoot()

        assertEquals(24f, (bounds.right - bounds.left).value, 0.5f)
        assertEquals(24f, (bounds.bottom - bounds.top).value, 0.5f)
    }
}
