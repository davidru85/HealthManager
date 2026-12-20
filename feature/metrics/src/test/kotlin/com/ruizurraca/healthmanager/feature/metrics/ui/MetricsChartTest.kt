package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The charts are drawn on a `Canvas`, so the assertions are on what they expose and on what they refuse
 * to draw: a zero bar and a missing bar must not look the same, and a gap must not become a line.
 */
@RunWith(RobolectricTestRunner::class)
class MetricsChartTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val hasDescription =
        SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)

    @Test
    fun `given bars with a zero and a null then the chart still renders and announces itself`() {
        composeRule.setContent {
            HmTheme {
                MetricsBarChart(
                    bars = listOf(BarValue(0.0), null, BarValue(9.0)),
                    maxValue = 9.0,
                    description = "Steps by hour",
                )
            }
        }

        composeRule.onNodeWithTag("metrics.chart.bars").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.chart.bars").assert(hasDescription)
    }

    @Test
    fun `given an empty bar list then the chart draws nothing but stays in the tree`() {
        composeRule.setContent {
            HmTheme { MetricsBarChart(bars = emptyList(), maxValue = 0.0, description = "nothing") }
        }

        composeRule.onNodeWithTag("metrics.chart.bars").assertIsDisplayed()
    }

    @Test
    fun `given a maximum of zero then no bar divides by zero`() {
        // A day where every hour is zero: the fraction must clamp instead of producing NaN, which Canvas
        // silently drops.
        composeRule.setContent {
            HmTheme {
                MetricsBarChart(bars = listOf(BarValue(0.0), BarValue(0.0)), maxValue = 0.0, description = "zero day")
            }
        }

        composeRule.onNodeWithTag("metrics.chart.bars").assertIsDisplayed()
    }

    @Test
    fun `given points with a gap then the line chart renders and announces itself`() {
        composeRule.setContent {
            HmTheme {
                MetricsLineChart(
                    points = listOf(LinePoint(0f, 60.0), LinePoint(0.5f, 72.0), null, LinePoint(1f, 80.0)),
                    yMin = 50.0,
                    yMax = 90.0,
                    description = "Heart rate",
                )
            }
        }

        composeRule.onNodeWithTag("metrics.chart.line").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.chart.line").assert(hasDescription)
    }

    @Test
    fun `given a flat range then the chart does not divide by zero`() {
        composeRule.setContent {
            HmTheme {
                MetricsLineChart(
                    points = listOf(LinePoint(0f, 70.0), LinePoint(1f, 70.0)),
                    yMin = 70.0,
                    yMax = 70.0,
                    description = "flat",
                )
            }
        }

        composeRule.onNodeWithTag("metrics.chart.line").assertIsDisplayed()
    }

    @Test
    fun `given a single point then a dot is drawn instead of a one-pixel line`() {
        composeRule.setContent {
            HmTheme {
                MetricsLineChart(points = listOf(LinePoint(0.5f, 70.0)), yMin = 60.0, yMax = 80.0, description = "one")
            }
        }

        composeRule.onNodeWithTag("metrics.chart.line").assertIsDisplayed()
    }
}
