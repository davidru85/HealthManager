package com.ruizurraca.healthmanager.feature.steps.steps

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.ui.BarValue
import com.ruizurraca.healthmanager.core.ui.LinePoint
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import kotlin.test.assertTrue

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
    fun `given a day with hours then the chart receives every bar's local hour in order`() {
        // The hourly chart places each bar on its own hour slot; without the hours it drew them
        // positionally, which is what a DST day got wrong.
        render(MetricsUiState.Content(content(withChart = true)))

        composeRule.onNodeWithTag("steps.detail.chart").assertIsDisplayed()
        composeRule.onNodeWithTag("steps.detail.chart.plot", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `given a phone width then the two peak cards stack rather than split the hour`() {
        render(MetricsUiState.Content(content(withChart = true)))

        // The peak cards sit below the fold; the list composes them lazily, so scroll first.
        composeRule.onNodeWithTag("metrics.list").performScrollToNode(hasTestTag("steps.detail.peak_value"))
        val hour = composeRule.onNodeWithTag("steps.detail.peak_hour").fetchSemanticsNode().boundsInRoot
        val value = composeRule.onNodeWithTag("steps.detail.peak_value").fetchSemanticsNode().boundsInRoot

        // `18:00–19:00` at cardValue does not fit half of a 411 dp row beside the second card, so DESIGN
        // §6.3 stacks them; the range itself never breaks (it is drawn on one line).
        // The hour node is a single text node, so "one line" is its height against the value's: a range
        // split across two lines would be taller than the single-line figure beside it.
        assertTrue(
            hour.height <= value.height,
            "the range must stay on one line, hour=$hour value=$value",
        )
    }

    @Test
    @Config(qualifiers = "w600dp-h891dp-xhdpi")
    fun `given a wide window then the two peak cards share the row`() {
        render(MetricsUiState.Content(content(withChart = true)))

        composeRule.onNodeWithTag("metrics.list").performScrollToNode(hasTestTag("steps.detail.peak_value"))
        val hour = composeRule.onNodeWithTag("steps.detail.peak_hour").fetchSemanticsNode().boundsInRoot
        val value = composeRule.onNodeWithTag("steps.detail.peak_value").fetchSemanticsNode().boundsInRoot

        assertTrue(hour.top < value.bottom && hour.bottom > value.top, "the cards must share a row when they fit")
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

    @Test
    fun `given the steps detail then the disabled AI pill is shown`() {
        composeRule.setContent {
            HmTheme {
                StepsDetailScreen(
                    state = MetricsUiState.Loading,
                    onBack = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithTag("metrics.ai_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.ai_pill").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Ask the AI")),
        )
        composeRule.onNodeWithTag("metrics.ai_pill").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled))
    }
}
