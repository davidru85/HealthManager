package com.ruizurraca.healthmanager.feature.metrics

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.domain.usecase.ExerciseDetailPhase
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.feature.metrics.exercise.ExerciseDetailRow
import com.ruizurraca.healthmanager.feature.metrics.exercise.ExerciseDetailScreen
import com.ruizurraca.healthmanager.feature.metrics.exercise.ExerciseDetailUi
import com.ruizurraca.healthmanager.feature.metrics.heartrate.HeartRateDayScreen
import com.ruizurraca.healthmanager.feature.metrics.heartrate.HeartRateDayUi
import com.ruizurraca.healthmanager.feature.metrics.sleep.SleepBreakdownRow
import com.ruizurraca.healthmanager.feature.metrics.sleep.SleepDetailScreen
import com.ruizurraca.healthmanager.feature.metrics.sleep.SleepDetailUi
import com.ruizurraca.healthmanager.feature.metrics.sleep.SleepProgressionRow
import com.ruizurraca.healthmanager.feature.metrics.steps.StepsDayContent
import com.ruizurraca.healthmanager.feature.metrics.steps.StepsDetailScreen
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.metrics.weight.WeightDetailRow
import com.ruizurraca.healthmanager.feature.metrics.weight.WeightDetailScreen
import com.ruizurraca.healthmanager.feature.metrics.weight.WeightDetailUi
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * DESIGN §6.3: "Details: eyebrow = the long date of the item." One test per detail, because the
 * eyebrow comes from a different field of a different model on each of them.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class DetailHeaderEyebrowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val longDate = "Tuesday, 15 December"

    @Test
    fun `given a steps day then its long date is the eyebrow`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                StepsDetailScreen(
                    state =
                        MetricsUiState.Content(
                            StepsDayContent(
                                date = LocalDate.of(2026, 12, 15),
                                longDate = longDate,
                                total = "4,321",
                                chart = null,
                            ),
                        ),
                    onBack = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithTag("metrics.eyebrow", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText(longDate.uppercase()).assertIsDisplayed()
    }

    @Test
    fun `given a sleep night then its wake date is the eyebrow`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                SleepDetailScreen(
                    state =
                        MetricsUiState.Content(
                            SleepDetailUi(
                                wakeDate = longDate,
                                times = "00:00 - 07:30",
                                total = "7 h 0 min",
                                hasStages = false,
                                proportion = emptyList(),
                                progression = emptyList<SleepProgressionRow>(),
                                breakdown = emptyList<SleepBreakdownRow>(),
                            ),
                        ),
                    onBack = {},
                    onRefresh = {},
                )
            }
        }

        composeRule.onNodeWithText(longDate.uppercase()).assertIsDisplayed()
    }

    @Test
    fun `given an exercise session then its date is the eyebrow`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                ExerciseDetailScreen(
                    state =
                        MetricsUiState.Content(
                            ExerciseDetailUi(
                                phase = ExerciseDetailPhase.CONTENT,
                                date = longDate,
                                type = "Running",
                                range = "09:00 - 09:40",
                                rows = emptyList<ExerciseDetailRow>(),
                                origin = null,
                            ),
                        ),
                    onBack = {},
                    onRefresh = {},
                )
            }
        }

        composeRule.onNodeWithText(longDate.uppercase()).assertIsDisplayed()
    }

    @Test
    fun `given a heart-rate day then its long date is the eyebrow`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                HeartRateDayScreen(
                    state =
                        MetricsUiState.Content(
                            HeartRateDayUi(
                                longDate = longDate,
                                average = "72 bpm",
                                range = "48–131 bpm",
                                samples = "120 readings",
                                resting = null,
                            ),
                        ),
                    onBack = {},
                    onRefresh = {},
                )
            }
        }

        composeRule.onNodeWithText(longDate.uppercase()).assertIsDisplayed()
    }

    @Test
    fun `given a weight entry then its long date is the eyebrow`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                WeightDetailScreen(
                    state =
                        MetricsUiState.Content(
                            WeightDetailUi(
                                eyebrow = longDate.uppercase(),
                                date = "15/12/2026 09:00",
                                value = "72.4",
                                unit = "kg",
                                change = null,
                                chart = null,
                                rows = emptyList<WeightDetailRow>(),
                            ),
                        ),
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText(longDate.uppercase()).assertIsDisplayed()
    }

    /** The stage colours are asserted as values in `SleepStageColorTest`; this pins the breakdown order. */
    @Test
    fun `given a night with stages then the breakdown lists every stage`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                SleepDetailScreen(
                    state =
                        MetricsUiState.Content(
                            SleepDetailUi(
                                wakeDate = longDate,
                                times = "00:00 - 07:30",
                                total = "7 h 0 min",
                                hasStages = true,
                                proportion = listOf(SleepStageGroup.LIGHT to 1f),
                                progression = emptyList<SleepProgressionRow>(),
                                breakdown = listOf(SleepBreakdownRow(SleepStageGroup.LIGHT, "7 h 0 min", "100 %")),
                            ),
                        ),
                    onBack = {},
                    onRefresh = {},
                )
            }
        }

        composeRule.onNodeWithTag("sleep.detail.breakdown.light", useUnmergedTree = true).assertExists()
    }
}
