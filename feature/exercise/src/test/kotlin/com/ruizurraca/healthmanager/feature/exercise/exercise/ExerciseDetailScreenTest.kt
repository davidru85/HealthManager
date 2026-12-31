package com.ruizurraca.healthmanager.feature.exercise.exercise

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.domain.usecase.ExerciseDetailPhase
import com.ruizurraca.healthmanager.core.ui.HeartRateChartCardUi
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.exercise.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** `exercise/{sessionId}`: the header, the four rows, the origin, the card and the missing case. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class ExerciseDetailScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun ui() =
        ExerciseDetailUi(
            phase = ExerciseDetailPhase.CONTENT,
            date = "Tuesday, 15 December",
            type = "Running",
            range = "09:00 - 09:40",
            rows =
                listOf(
                    ExerciseDetailRow(R.string.exercise_row_type, "Running"),
                    ExerciseDetailRow(R.string.exercise_row_duration, "40 min"),
                    ExerciseDetailRow(R.string.exercise_row_start, "09:00"),
                    ExerciseDetailRow(R.string.exercise_row_end, "09:40"),
                ),
            origin = "Fitbit",
        )

    private fun card() =
        HeartRateChartCardUi(
            min = "50",
            avg = "90",
            max = "140",
            yMin = 45.0,
            yMax = 145.0,
            yLabels = listOf("45", "81", "126"),
            startLabel = "09:00",
            endLabel = "09:40",
            chartPoints = emptyList(),
            description = "Min 50 bpm, average 90 bpm, max 140 bpm",
        )

    @Test
    fun `given a session then the header the summary and the origin are drawn`() {
        composeRule.setContent {
            HmTheme {
                ExerciseDetailScreen(
                    state = MetricsUiState.Content(ui()),
                    onBack = {},
                    onRefresh = {},
                )
            }
        }

        composeRule.onNodeWithTag("exercise.detail.type").assertIsDisplayed()
        composeRule.onNodeWithTag("exercise.detail.summary").assertIsDisplayed()
        composeRule.onNodeWithTag("exercise.detail.origin").assertIsDisplayed()
        composeRule.onNodeWithText("40 min").assertIsDisplayed()
    }

    @Test
    fun `given no heart rate samples then the heart rate card is absent`() {
        composeRule.setContent {
            HmTheme {
                ExerciseDetailScreen(
                    state = MetricsUiState.Content(ui()),
                    onBack = {},
                    onRefresh = {},
                    heartRate = null,
                )
            }
        }

        composeRule.onNodeWithTag("hr.card").assertDoesNotExist()
        composeRule.onNodeWithTag("exercise.detail.summary").assertIsDisplayed()
    }

    @Test
    fun `given heart rate samples then the shared card is drawn`() {
        composeRule.setContent {
            HmTheme {
                ExerciseDetailScreen(
                    state = MetricsUiState.Content(ui()),
                    onBack = {},
                    onRefresh = {},
                    heartRate = card(),
                )
            }
        }

        composeRule.onNodeWithTag("hr.card").assertIsDisplayed()
    }

    @Test
    fun `given an unknown id then No records is drawn`() {
        composeRule.setContent {
            HmTheme {
                ExerciseDetailScreen(
                    state = MetricsUiState.NoData,
                    onBack = {},
                    onRefresh = {},
                )
            }
        }

        composeRule.onNodeWithText("No records").assertIsDisplayed()
    }

    @Test
    fun `given a deleted session then the body is No records and the summary is absent`() {
        composeRule.setContent {
            HmTheme {
                ExerciseDetailScreen(
                    state = MetricsUiState.Content(null),
                    onBack = {},
                    onRefresh = {},
                )
            }
        }

        composeRule.onNodeWithText("No records").assertIsDisplayed()
        composeRule.onNodeWithTag("exercise.detail.summary").assertDoesNotExist()
    }

    @Test
    fun `given the exercise detail then the disabled AI pill is shown`() {
        composeRule.setContent {
            HmTheme {
                ExerciseDetailScreen(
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
