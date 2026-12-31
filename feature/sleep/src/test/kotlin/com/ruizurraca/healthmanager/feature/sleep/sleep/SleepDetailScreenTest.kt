package com.ruizurraca.healthmanager.feature.sleep.sleep

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** `sleep/{sessionId}`: both states the night can be in, and the no-stages replacement. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class SleepDetailScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun ui(
        hasStages: Boolean = true,
        breakdown: List<SleepBreakdownRow> =
            listOf(SleepBreakdownRow(SleepStageGroup.LIGHT, "4 h 0 min", "60 %")),
    ) = SleepDetailUi(
        wakeDate = "Tuesday, 15 December",
        times = "00:00 - 07:30",
        total = "7 h 0 min",
        hasStages = hasStages,
        proportion = listOf(SleepStageGroup.LIGHT to 1f),
        progression = SleepStageGroup.entries.map { SleepProgressionRow(it, emptyList()) },
        breakdown = breakdown,
    )

    @Test
    fun `given a night with stages then the header the proportion the progression and the breakdown are drawn`() {
        composeRule.setContent {
            HmTheme {
                SleepDetailScreen(
                    state = MetricsUiState.Content(ui()),
                    onBack = {},
                    onRefresh = {},
                )
            }
        }

        composeRule.onNodeWithTag("sleep.detail.total").assertIsDisplayed()
        composeRule.onNodeWithTag("sleep.detail.chip").assertIsDisplayed()
        composeRule.onNodeWithTag("sleep.detail.proportion").assertIsDisplayed()
        composeRule.onNodeWithTag("sleep.detail.breakdown.light").assertExists()
    }

    @Test
    fun `given a night without stages then the no stages line replaces the cards`() {
        composeRule.setContent {
            HmTheme {
                SleepDetailScreen(
                    state = MetricsUiState.Content(ui(hasStages = false, breakdown = emptyList())),
                    onBack = {},
                    onRefresh = {},
                )
            }
        }

        composeRule.onNodeWithTag("sleep.detail.no_stages").assertIsDisplayed()
        composeRule.onNodeWithTag("sleep.detail.proportion").assertDoesNotExist()
        composeRule.onNodeWithTag("sleep.detail.breakdown.light").assertDoesNotExist()
    }

    @Test
    fun `given a deleted id then the header is not drawn and No records is`() {
        composeRule.setContent {
            HmTheme {
                SleepDetailScreen(
                    state = MetricsUiState.Content(null),
                    onBack = {},
                    onRefresh = {},
                )
            }
        }

        composeRule.onNodeWithText("No records").assertIsDisplayed()
        composeRule.onNodeWithTag("sleep.detail.total").assertDoesNotExist()
    }

    @Test
    fun `given a night with two breakdown rows then both are drawn`() {
        composeRule.setContent {
            HmTheme {
                SleepDetailScreen(
                    state =
                        MetricsUiState.Content(
                            ui(
                                breakdown =
                                    listOf(
                                        SleepBreakdownRow(SleepStageGroup.LIGHT, "4 h 0 min", "60 %"),
                                        SleepBreakdownRow(SleepStageGroup.DEEP, "2 h 0 min", "30 %"),
                                    ),
                            ),
                        ),
                    onBack = {},
                    onRefresh = {},
                )
            }
        }

        composeRule.onNodeWithTag("sleep.detail.breakdown.light").assertExists()
        composeRule.onNodeWithTag("sleep.detail.breakdown.deep").assertExists()
    }

    /** DESIGN §14.7: the stage proportion bar is 24 dp high, and each segment fills it. */
    @Test
    fun `given stages then each proportion segment is as tall as the bar`() {
        composeRule.setContent {
            HmTheme {
                SleepDetailScreen(state = MetricsUiState.Content(ui()), onBack = {}, onRefresh = {})
            }
        }

        composeRule
            .onNodeWithTag("sleep.detail.proportion.segment.light", useUnmergedTree = true)
            .assertHeightIsEqualTo(24.dp)
    }

    @Test
    fun `given the sleep detail then the disabled AI pill is shown`() {
        composeRule.setContent {
            HmTheme {
                SleepDetailScreen(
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
