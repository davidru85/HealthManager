package com.ruizurraca.healthmanager.feature.weight.weight

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.weight.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** `weight/{weightId}`: the hero, the four rows, the chart's presence rule and every state. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class WeightDetailScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun ui(chart: WeightDetailChart? = null) =
        WeightDetailUi(
            eyebrow = "TUESDAY, 15 DECEMBER",
            date = "15/12/2026 09:00",
            value = "75.0",
            unit = "kg",
            change = "\u22125.0 kg",
            chart = chart,
            rows =
                listOf(
                    WeightDetailRow(R.string.weight_row_date, "15/12/2026 09:00"),
                    WeightDetailRow(R.string.weight_row_change, "\u22125.0 kg"),
                    WeightDetailRow(R.string.weight_row_source, "Fitbit"),
                    WeightDetailRow(R.string.weight_value, "75.0 kg"),
                ),
        )

    @Test
    fun `given an entry then the hero the change and the four rows are drawn`() {
        composeRule.setContent {
            HmTheme { WeightDetailScreen(state = MetricsUiState.Content(ui()), onBack = {}) }
        }

        composeRule.onNodeWithTag("weight.detail.value").assertIsDisplayed()
        composeRule.onNodeWithTag("weight.detail.change").assertIsDisplayed()
        composeRule.onNodeWithTag("weight.detail.row.${R.string.weight_row_source}").assertIsDisplayed()
    }

    @Test
    fun `given one entry then the chart is not composed`() {
        composeRule.setContent {
            HmTheme { WeightDetailScreen(state = MetricsUiState.Content(ui(chart = null)), onBack = {}) }
        }

        composeRule.onNodeWithTag("weight.detail.chart").assertDoesNotExist()
        composeRule.onNodeWithTag("weight.detail.value").assertIsDisplayed()
    }

    @Test
    fun `given a trend then the chart is drawn`() {
        composeRule.setContent {
            HmTheme {
                WeightDetailScreen(
                    state =
                        MetricsUiState.Content(
                            ui(
                                chart =
                                    WeightDetailChart(
                                        points = emptyList(),
                                        yMin = 74.0,
                                        yMax = 81.0,
                                        yLabels = listOf("74.0", "77.5", "81.0"),
                                        xLabels = listOf("15 Mar", "15 Dec"),
                                        dashedAt = 79.0,
                                    ),
                            ),
                        ),
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithTag("weight.detail.chart").assertIsDisplayed()
    }

    @Test
    fun `given a deleted id then the header renders with No records`() {
        composeRule.setContent {
            HmTheme { WeightDetailScreen(state = MetricsUiState.NoData, onBack = {}) }
        }

        composeRule.onNodeWithText("No records").assertIsDisplayed()
        composeRule.onNodeWithTag("weight.detail.value").assertDoesNotExist()
    }

    @Test
    fun `given the weight detail then the disabled AI pill is shown`() {
        composeRule.setContent { HmTheme { WeightDetailScreen(state = MetricsUiState.Loading, onBack = {}) } }

        composeRule.onNodeWithTag("metrics.ai_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.ai_pill").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Ask the AI")),
        )
        composeRule.onNodeWithTag("metrics.ai_pill").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled))
    }
}
