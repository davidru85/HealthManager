package com.ruizurraca.healthmanager

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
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
 * P17-02: the five detail screens keep their P17-01 rule for automatic runs and gain the shared
 * running line for a sync the user started. The flag reaches them through each route's own
 * `progress` flow; these tests drive the screens with the value that flow produces.
 */
@RunWith(RobolectricTestRunner::class)
class DetailUserRequestedSyncTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun assertRunningLine(visible: Boolean) {
        if (visible) {
            composeRule.onNodeWithTag("metrics.progress").assertExists()
        } else {
            composeRule.onNodeWithTag("metrics.progress").assertDoesNotExist()
        }
    }

    @Test
    fun `given a user requested run then the steps detail shows the shared running line`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                StepsDetailScreen(MetricsUiState.NoData, onBack = {}, onGrant = {}, progress = true)
            }
        }
        assertRunningLine(visible = true)
    }

    @Test
    fun `given an automatic run then the steps detail keeps its quiet presentation`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                StepsDetailScreen(MetricsUiState.NoData, onBack = {}, onGrant = {}, progress = false)
            }
        }
        assertRunningLine(visible = false)
    }

    @Test
    fun `given a user requested run then the heart rate day shows the shared running line`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                HeartRateDayScreen(
                    MetricsUiState.NoData,
                    onBack = {},
                    onRefresh = {},
                    progress = true,
                    heartRate = null,
                    onGrant = {},
                )
            }
        }
        assertRunningLine(visible = true)
    }

    @Test
    fun `given a user requested run then the sleep detail shows the shared running line`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                SleepDetailScreen(MetricsUiState.NoData, onBack = {}, onRefresh = {}, progress = true, onGrant = {})
            }
        }
        assertRunningLine(visible = true)
    }

    @Test
    fun `given a user requested run then the weight detail shows the shared running line`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                WeightDetailScreen(MetricsUiState.NoData, onBack = {}, progress = true, onGrant = {})
            }
        }
        assertRunningLine(visible = true)
    }

    @Test
    fun `given a user requested run then the exercise detail shows the shared running line`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                ExerciseDetailScreen(MetricsUiState.NoData, onBack = {}, onRefresh = {}, progress = true, onGrant = {})
            }
        }
        assertRunningLine(visible = true)
    }

    @Test
    fun `given the flag clears then the line disappears`() {
        var running by mutableStateOf(true)
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                StepsDetailScreen(MetricsUiState.NoData, onBack = {}, onGrant = {}, progress = running)
            }
        }
        assertRunningLine(visible = true)

        running = false
        composeRule.waitForIdle()

        assertRunningLine(visible = false)
    }
}
