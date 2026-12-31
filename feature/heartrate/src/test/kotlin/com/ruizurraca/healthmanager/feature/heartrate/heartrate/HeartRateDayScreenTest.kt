package com.ruizurraca.healthmanager.feature.heartrate.heartrate

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.ui.HeartRateChartCardUi
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** `heartrate/{date}`: the hero, the shared card, the no-samples line and the missing day. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class HeartRateDayScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun ui(
        resting: String? = null,
        samples: String? = "42 readings",
    ) = HeartRateDayUi(
        longDate = "Tuesday, 15 December",
        average = "72 bpm",
        range = "60–110 bpm",
        resting = resting,
        samples = samples,
    )

    private fun restingOnly() =
        HeartRateDayUi(
            longDate = "Tuesday, 15 December",
            average = null,
            range = null,
            resting = "58 bpm",
            samples = null,
        )

    private fun card() =
        HeartRateChartCardUi(
            min = "60",
            avg = "72",
            max = "110",
            yMin = 55.0,
            yMax = 115.0,
            yLabels = listOf("45", "81", "126"),
            startLabel = "00:00",
            endLabel = "23:59",
            chartPoints = emptyList(),
            description = "Min 60 bpm, average 72 bpm, max 110 bpm",
        )

    @Test
    fun `given a day with readings then the hero and the shared card are drawn`() {
        composeRule.setContent {
            HmTheme {
                HeartRateDayScreen(
                    state = MetricsUiState.Content(ui()),
                    onBack = {},
                    onRefresh = {},
                    heartRate = card(),
                )
            }
        }

        composeRule.onNodeWithTag("heartrate.detail.avg").assertIsDisplayed()
        composeRule.onNodeWithTag("heartrate.detail.range").assertIsDisplayed()
        composeRule.onNodeWithTag("heartrate.detail.chart").assertIsDisplayed()
    }

    @Test
    fun `given a day with no points then the chart is absent and the no samples line is shown`() {
        composeRule.setContent {
            HmTheme {
                HeartRateDayScreen(
                    state = MetricsUiState.Content(ui()),
                    onBack = {},
                    onRefresh = {},
                    heartRate = null,
                )
            }
        }

        composeRule.onNodeWithTag("heartrate.detail.chart").assertDoesNotExist()
        composeRule.onNodeWithTag("heartrate.detail.no_samples").assertIsDisplayed()
    }

    @Test
    fun `given a resting-only day then the resting value is shown and no chart is drawn`() {
        // The list opens this screen for a day P5-14 created out of resting readings alone. Saying
        // "no readings this day" there would contradict the resting line the list just showed.
        composeRule.setContent {
            HmTheme {
                HeartRateDayScreen(
                    state = MetricsUiState.Content(restingOnly()),
                    onBack = {},
                    onRefresh = {},
                    heartRate = null,
                )
            }
        }

        composeRule.onNodeWithTag("heartrate.detail.resting").assertIsDisplayed()
        composeRule.onNodeWithText("Resting 58 bpm").assertIsDisplayed()
        composeRule.onNodeWithTag("heartrate.detail.no_samples").assertDoesNotExist()
        composeRule.onNodeWithTag("heartrate.detail.avg").assertDoesNotExist()
        composeRule.onNodeWithTag("heartrate.detail.samples").assertDoesNotExist()
    }

    @Test
    fun `given a future or deleted date then the header renders with No records`() {
        composeRule.setContent {
            HmTheme {
                HeartRateDayScreen(
                    state = MetricsUiState.NoData,
                    onBack = {},
                    onRefresh = {},
                )
            }
        }

        composeRule.onNodeWithText("No records").assertIsDisplayed()
        composeRule.onNodeWithTag("heartrate.detail.avg").assertDoesNotExist()
    }

    @Test
    fun `given the heart rate detail then the disabled AI pill is shown`() {
        composeRule.setContent {
            HmTheme {
                HeartRateDayScreen(
                    state = MetricsUiState.Loading,
                    onBack = {},
                    onRefresh = {},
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
