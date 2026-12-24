package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * DESIGN §12: every chart is one semantics node whose spoken description carries its figures, and a
 * chart with nothing to draw still tells the reader why. The drawing itself is asserted through
 * [ChartGeometry] and [ChartGeometryTest]; a capture of a `Canvas` under Robolectric is transparent.
 */
@RunWith(RobolectricTestRunner::class)
class MetricsChartPrimitivesTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val hasDescription = SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)

    @Test
    fun `given the hourly chart then it renders and announces its figures`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                MetricsHourlyChart(
                    bars = listOf(BarValue(120.0), BarValue(0.0), BarValue(900.0)),
                    hours = listOf(6, 7, 8),
                    maxValue = 900.0,
                    cumulative = listOf(0.1, 0.1, 1.0),
                    accent = AccentKey.STEPS,
                    xLabels = listOf("0h", "6h", "12h", "18h", "24h"),
                    description = "Steps by hour, total 1,020",
                )
            }
        }

        composeRule.onNodeWithTag("metrics.chart.hourly").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.chart.hourly").assert(hasDescription)
    }

    @Test
    fun `given the hourly chart with no bars then it stays in the tree and draws nothing`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                MetricsHourlyChart(
                    bars = emptyList(),
                    hours = emptyList(),
                    maxValue = 0.0,
                    cumulative = emptyList(),
                    accent = AccentKey.STEPS,
                    xLabels = emptyList(),
                    description = "Steps by hour, no data",
                )
            }
        }

        composeRule.onNodeWithTag("metrics.chart.hourly").assertIsDisplayed()
    }

    @Test
    fun `given a repeated hour then the chart still draws both bars`() {
        // A 25-bucket DST day: two buckets share local hour 2. Nothing must be dropped or doubled.
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                MetricsHourlyChart(
                    bars = listOf(BarValue(10.0), BarValue(20.0), BarValue(30.0)),
                    hours = listOf(1, 2, 2),
                    maxValue = 30.0,
                    cumulative = listOf(0.16, 0.5, 1.0),
                    accent = AccentKey.STEPS,
                    xLabels = listOf("0h", "24h"),
                    description = "Steps by hour, DST day",
                )
            }
        }

        composeRule.onNodeWithTag("metrics.chart.hourly").assertIsDisplayed()
    }

    @Test
    fun `given a labeled bar with no value then it draws nothing but the description stays`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                MetricsLabeledBarChart(
                    bars =
                        listOf(
                            LabeledBar("Mon", "7.2h", 7.2),
                            LabeledBar("Tue", null, null),
                            LabeledBar("Wed", "0", 0.0),
                        ),
                    accent = AccentKey.SLEEP,
                    description = "Sleep, last 7 nights",
                )
            }
        }

        composeRule.onNodeWithTag("metrics.chart.labeled").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.chart.labeled").assert(hasDescription)
    }

    @Test
    fun `given seven labeled bars then the chart renders every slot`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                MetricsLabeledBarChart(
                    bars = (1..7).map { LabeledBar("D$it", "${it}h", it.toDouble()) },
                    accent = AccentKey.SLEEP,
                    description = "Sleep, last 7 nights",
                )
            }
        }

        composeRule.onNodeWithTag("metrics.chart.labeled").assertIsDisplayed()
    }

    @Test
    fun `given a trend with a gap then the line breaks and the chart announces itself`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                MetricsTrendChart(
                    points = listOf(LinePoint(0f, 60.0), LinePoint(0.5f, 72.0), null, LinePoint(1f, 80.0)),
                    yMin = 50.0,
                    yMax = 90.0,
                    yLabels = listOf("50", "70", "90"),
                    xLabels = listOf("1 Dec", "24 Dec"),
                    accent = AccentKey.HEART_RATE,
                    description = "Heart rate, 60 to 80 bpm",
                )
            }
        }

        composeRule.onNodeWithTag("metrics.chart.trend").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.chart.trend").assert(hasDescription)
    }

    @Test
    fun `given a single point then a dot is drawn instead of a one pixel line`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                MetricsTrendChart(
                    points = listOf(LinePoint(0.5f, 70.0)),
                    yMin = 60.0,
                    yMax = 80.0,
                    yLabels = listOf("60", "70", "80"),
                    xLabels = listOf("08:00", "09:00"),
                    description = "one reading",
                )
            }
        }

        composeRule.onNodeWithTag("metrics.chart.trend").assertIsDisplayed()
    }

    @Test
    fun `given a flat trend then the chart does not divide by zero`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                MetricsTrendChart(
                    points = listOf(LinePoint(0f, 70.0), LinePoint(1f, 70.0)),
                    yMin = 70.0,
                    yMax = 70.0,
                    yLabels = listOf("70", "70", "70"),
                    xLabels = listOf("1 Dec", "24 Dec"),
                    accent = AccentKey.HEART_RATE,
                    description = "flat",
                )
            }
        }

        composeRule.onNodeWithTag("metrics.chart.trend").assertIsDisplayed()
    }

    @Test
    fun `given a filled trend with a dashed line then it renders`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                MetricsTrendChart(
                    points = listOf(LinePoint(0f, 72.0), LinePoint(0.5f, 71.2), LinePoint(1f, 71.8)),
                    yMin = 70.0,
                    yMax = 73.0,
                    yLabels = listOf("70.0", "71.5", "73.0"),
                    xLabels = listOf("1 Dec", "24 Dec"),
                    accent = AccentKey.WEIGHT,
                    description = "Weight, 70.0 to 73.0 kg",
                    fill = true,
                    dashedAt = 71.8,
                    showDots = true,
                )
            }
        }

        composeRule.onNodeWithTag("metrics.chart.trend").assertIsDisplayed()
    }
}
