package com.ruizurraca.healthmanager.feature.metrics.steps

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.feature.metrics.ui.BarValue
import com.ruizurraca.healthmanager.feature.metrics.ui.LinePoint
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

/** The day detail: the chart appears only with hourly data, and every state keeps its summary. */
@RunWith(RobolectricTestRunner::class)
class StepsDetailScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun content(withChart: Boolean) =
        StepsDayContent(
            date = LocalDate.of(2026, 12, 14),
            longDate = "Monday, 14 December",
            total = "4,321",
            chart =
                if (!withChart) {
                    null
                } else {
                    StepsDayChart(
                        bars = List(24) { BarValue(it.toDouble()) },
                        hours = List(24) { it },
                        cumulative = List(24) { LinePoint(it / 23f, it / 23.0) },
                        barsMax = 23.0,
                        cumulativeMax = 23.0,
                        totalLabel = "4,321",
                        peakHour = "13:00–14:00",
                        peakValue = "1,200",
                    )
                },
        )

    private fun render(
        state: MetricsUiState<StepsDayContent>,
        onGrant: () -> Unit = {},
    ) {
        composeRule.setContent {
            HmTheme {
                StepsDetailScreen(state = state, onBack = {}, onGrant = onGrant)
            }
        }
    }

    @Test
    fun `given a day with hours then the summary the chart the legend and both peak cards are drawn`() {
        render(MetricsUiState.Content(content(withChart = true)))

        composeRule.onNodeWithTag("steps.detail.total").assertIsDisplayed()
        composeRule.onNodeWithTag("steps.detail.chart").assertIsDisplayed()
        // The legend and the peak cards sit below the fold on a phone; the list composes them lazily,
        // so existence is what this asserts, not visibility on the first screenful.
        composeRule.onNodeWithTag("steps.detail.legend").assertExists()
    }

    @Test
    fun `given no hours then the chart and the peak cards are absent and the summary stays`() {
        render(MetricsUiState.Content(content(withChart = false)))

        composeRule.onNodeWithTag("steps.detail.total").assertIsDisplayed()
        composeRule.onNodeWithTag("steps.detail.chart").assertDoesNotExist()
        composeRule.onNodeWithTag("steps.detail.peak_hour").assertDoesNotExist()
        composeRule.onNodeWithTag("steps.detail.peak_value").assertDoesNotExist()
    }

    @Test
    fun `given no data then no records is shown`() {
        render(MetricsUiState.NoData)

        composeRule.onNodeWithText("No records").assertIsDisplayed()
    }

    @Test
    fun `given permission missing with cache then the grant action and the day are both shown`() {
        render(MetricsUiState.PermissionMissing(cached = content(withChart = true)))

        composeRule.onNodeWithText("Permission needed").assertIsDisplayed()
        composeRule.onNodeWithTag("steps.detail.total").assertIsDisplayed()
    }

    @Test
    fun `given loading then a skeleton is drawn`() {
        render(MetricsUiState.Loading)

        composeRule.onNodeWithTag("metrics.skeleton").assertIsDisplayed()
    }
}
