package com.ruizurraca.healthmanager.feature.steps

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * DESIGN §5.2: the seven-day strip is a `Canvas`, which draws nothing a screen reader can read. Without
 * a description the chart is an empty box to a blind user — and the hero is the primary number of the
 * screen, so "empty box" is the whole top of the dashboard.
 */
@RunWith(RobolectricTestRunner::class)
class StepsWeekChartDescriptionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(days: List<StepsWeekDay>) {
        composeRule.setContent { HmTheme(dynamicColor = false) { WeekChart(days = days) } }
    }

    @Test
    fun `given a week with values then the chart describes every day and its count`() {
        render(
            listOf(
                StepsWeekDay("Mon", "4,000", isToday = false, count = 4_000),
                StepsWeekDay("Tue", "9,800", isToday = true, count = 9_800),
                StepsWeekDay("Wed", null, isToday = false),
                StepsWeekDay("Thu", "0", isToday = false, count = 0),
            ),
        )

        // Every day is spoken with its count; a day without data says so, and a real zero is a zero.
        composeRule
            .onNodeWithContentDescription("Steps, last 7 days: Mon 4,000, Tue 9,800, Wed none, Thu 0")
            .assertExists()
    }

    @Test
    fun `given a single day then the description names it`() {
        render(listOf(StepsWeekDay("Mon", "4,000", isToday = true, count = 4_000)))

        composeRule.onNodeWithContentDescription("Steps, last 7 days: Mon 4,000").assertExists()
    }

    @Test
    fun `given an empty week then the chart announces nothing`() {
        render(emptyList())

        // A description of a chart with no bars would claim a week the app does not have.
        composeRule.onNodeWithTag("steps.week_chart").assertIsDisplayed()
        composeRule
            .onNodeWithTag(
                "steps.week_chart",
            ).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
    }
}
