package com.ruizurraca.healthmanager.feature.metrics

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.feature.metrics.calories.CaloriesListScreen
import com.ruizurraca.healthmanager.feature.metrics.exercise.ExerciseDetailScreen
import com.ruizurraca.healthmanager.feature.metrics.exercise.ExerciseListScreen
import com.ruizurraca.healthmanager.feature.metrics.heartrate.HeartRateDayScreen
import com.ruizurraca.healthmanager.feature.metrics.heartrate.HeartRateListScreen
import com.ruizurraca.healthmanager.feature.metrics.sleep.SleepDetailScreen
import com.ruizurraca.healthmanager.feature.metrics.sleep.SleepListScreen
import com.ruizurraca.healthmanager.feature.metrics.steps.StepsDetailScreen
import com.ruizurraca.healthmanager.feature.metrics.steps.StepsListScreen
import com.ruizurraca.healthmanager.feature.metrics.ui.AiPill
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsBanner
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsNoRecords
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsPermission
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsScreen
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsSkeletonCard
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.metrics.weight.WeightDetailScreen
import com.ruizurraca.healthmanager.feature.metrics.weight.WeightListScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * DESIGN §3.9: **every** list and detail screen sits in the shared `Scaffold`, in the dark theme, so no
 * text or icon can fall back to the default black. This file renders one state of each screen and
 * asserts the frame is there — the previous layout had no `Surface` or `Scaffold` at all, and the back
 * arrow disappeared into the background.
 */
@RunWith(RobolectricTestRunner::class)
class MetricsScaffoldEverywhereTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(block: @Composable () -> Unit) {
        composeRule.setContent { HmTheme(darkTheme = true, dynamicColor = false) { block() } }
    }

    private fun assertFramed() {
        composeRule.onNodeWithTag("metrics.frame").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.title").assertIsDisplayed()
    }

    @Test
    fun `given the steps list then it sits in the shared frame`() {
        render { StepsListScreen(MetricsUiState.NoData, onBack = {}, onRefresh = {}, onGrant = {}, onOpenDay = {}) }
        assertFramed()
    }

    @Test
    fun `given the steps detail then it sits in the shared frame`() {
        render { StepsDetailScreen(MetricsUiState.NoData, onBack = {}, onGrant = {}) }
        assertFramed()
    }

    @Test
    fun `given the sleep list then it sits in the shared frame`() {
        render { SleepListScreen(MetricsUiState.NoData, onBack = {}, onOpenSession = {}, onRefresh = {}, onGrant = {}) }
        assertFramed()
    }

    @Test
    fun `given the sleep detail then it sits in the shared frame`() {
        render { SleepDetailScreen(MetricsUiState.NoData, onBack = {}, onRefresh = {}) }
        assertFramed()
    }

    @Test
    fun `given the exercise list then it sits in the shared frame`() {
        render {
            ExerciseListScreen(MetricsUiState.NoData, onBack = {}, onOpenSession = {}, onRefresh = {}, onGrant = {})
        }
        assertFramed()
    }

    @Test
    fun `given the exercise detail then it sits in the shared frame`() {
        render { ExerciseDetailScreen(MetricsUiState.NoData, onBack = {}, onRefresh = {}) }
        assertFramed()
    }

    @Test
    fun `given the weight list then it sits in the shared frame`() {
        render {
            WeightListScreen(MetricsUiState.NoData, onBack = {}, onOpenEntry = {}, onRefresh = {}, onGrant = {})
        }
        assertFramed()
    }

    @Test
    fun `given the weight detail then it sits in the shared frame`() {
        render { WeightDetailScreen(MetricsUiState.NoData, onBack = {}) }
        assertFramed()
    }

    @Test
    fun `given the calories list then it sits in the shared frame`() {
        render { CaloriesListScreen(MetricsUiState.NoData, onBack = {}, onRefresh = {}, onGrant = {}) }
        assertFramed()
    }

    @Test
    fun `given the heart-rate list then it sits in the shared frame`() {
        render { HeartRateListScreen(MetricsUiState.NoData, onBack = {}, onOpenDay = {}, onRefresh = {}, onGrant = {}) }
        assertFramed()
    }

    @Test
    fun `given the heart-rate day then it sits in the shared frame`() {
        render { HeartRateDayScreen(MetricsUiState.NoData, onBack = {}, onRefresh = {}) }
        assertFramed()
    }

    @Test
    fun `given a stale freshness line then it is drawn with the warning icon`() {
        render {
            MetricsScreen(
                eyebrow = "Today",
                title = "Steps",
                onBack = {},
                freshness =
                    com.ruizurraca.healthmanager.feature.metrics.ui.MetricsFreshness(
                        text = "Updated 2 d ago",
                        isStale = true,
                    ),
            ) {
                item(key = "one") { Text("row") }
            }
        }

        composeRule.onNodeWithTag("metrics.freshness").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.freshness.warning").assertIsDisplayed()
    }

    @Test
    fun `given the four non-content states then each is drawn in the frame`() {
        render {
            androidx.compose.foundation.layout.Column {
                MetricsSkeletonCard()
                MetricsNoRecords()
                MetricsPermission(onGrant = {})
                MetricsBanner(text = "Could not refresh.")
                AiPill()
            }
        }

        listOf("metrics.skeleton", "metrics.no_records", "metrics.permission", "metrics.banner", "metrics.ai_pill")
            .forEach { tag -> composeRule.onNodeWithTag(tag).assertIsDisplayed() }
    }

    @Test
    fun `given a fresh line then no warning icon is drawn`() {
        render {
            MetricsScreen(
                eyebrow = "Today",
                title = "Steps",
                onBack = {},
                freshness =
                    com.ruizurraca.healthmanager.feature.metrics.ui.MetricsFreshness(
                        text = "Updated 5 min ago",
                        isStale = false,
                    ),
            ) {
                item(key = "one") { Text("row") }
            }
        }

        composeRule.onNodeWithTag("metrics.freshness.warning").assertDoesNotExist()
    }
}
