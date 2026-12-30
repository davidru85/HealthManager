package com.ruizurraca.healthmanager

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.exercise.exercise.ExerciseDetailScreen
import com.ruizurraca.healthmanager.feature.heartrate.heartrate.HeartRateDayScreen
import com.ruizurraca.healthmanager.feature.sleep.sleep.SleepDetailScreen
import com.ruizurraca.healthmanager.feature.steps.steps.StepsDetailScreen
import com.ruizurraca.healthmanager.feature.weight.weight.WeightDetailScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * P17-01: an automatic sync never shows a running visual on a detail. P17-02 added the shared progress
 * line for a sync the user started; `DetailUserRequestedSyncTest` owns the positive cases, and this
 * guard keeps the automatic one silent at the default (`progress = false`).
 */
@RunWith(RobolectricTestRunner::class)
class DetailNoRunningVisualTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun assertNoRunningVisual() {
        composeRule.onNodeWithTag("metrics.progress").assertDoesNotExist()
        composeRule.onNodeWithText("Updating…").assertDoesNotExist()
    }

    @Test
    fun `given the steps detail then it exposes no running visual`() {
        composeRule.setContent {
            HmTheme { StepsDetailScreen(MetricsUiState.NoData, onBack = {}, onGrant = {}) }
        }
        assertNoRunningVisual()
    }

    @Test
    fun `given the heart rate day then it exposes no running visual`() {
        composeRule.setContent {
            HmTheme {
                HeartRateDayScreen(
                    MetricsUiState.NoData,
                    onBack = {},
                    onRefresh = {},
                    heartRate = null,
                    onGrant = {},
                )
            }
        }
        assertNoRunningVisual()
    }

    @Test
    fun `given the sleep detail then it exposes no running visual`() {
        composeRule.setContent {
            HmTheme { SleepDetailScreen(MetricsUiState.NoData, onBack = {}, onRefresh = {}, onGrant = {}) }
        }
        assertNoRunningVisual()
    }

    @Test
    fun `given the weight detail then it exposes no running visual`() {
        composeRule.setContent {
            HmTheme { WeightDetailScreen(MetricsUiState.NoData, onBack = {}, onGrant = {}) }
        }
        assertNoRunningVisual()
    }

    @Test
    fun `given the exercise detail then it exposes no running visual`() {
        composeRule.setContent {
            HmTheme { ExerciseDetailScreen(MetricsUiState.NoData, onBack = {}, onRefresh = {}, onGrant = {}) }
        }
        assertNoRunningVisual()
    }
}
