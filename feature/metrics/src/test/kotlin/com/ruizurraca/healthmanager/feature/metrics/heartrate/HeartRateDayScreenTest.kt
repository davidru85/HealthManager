package com.ruizurraca.healthmanager.feature.metrics.heartrate

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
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

    private fun ui() =
        HeartRateDayUi(
            longDate = "Tuesday, 15 December",
            average = "72 bpm",
            range = "60–110 bpm",
        )

    private fun card() =
        HeartRateCardUi(
            min = "60",
            avg = "72",
            max = "110",
            yMin = 55.0,
            yMax = 115.0,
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
}
