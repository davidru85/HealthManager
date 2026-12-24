package com.ruizurraca.healthmanager.feature.metrics.heartrate

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The card exists only when there is a range, and its semantics carry the three figures. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class HeartRateCardBoxTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun ui() =
        HeartRateCardUi(
            min = "50",
            avg = "90",
            max = "140",
            yMin = 45.0,
            yMax = 145.0,
            yLabels = listOf("45", "81", "126"),
            startLabel = "09:00",
            endLabel = "10:00",
            chartPoints = emptyList(),
            description = "Min 50 bpm, average 90 bpm, max 140 bpm",
        )

    @Test
    fun `given no data then the card is not composed`() {
        composeRule.setContent { HmTheme { HeartRateCardBox(ui = null) } }

        composeRule.onNodeWithTag("hr.card").assertDoesNotExist()
    }

    @Test
    fun `given a range then the card and its three figures are drawn`() {
        composeRule.setContent { HmTheme { HeartRateCardBox(ui = ui()) } }

        composeRule.onNodeWithTag("hr.card").assertIsDisplayed()
        composeRule.onNodeWithTag("hr.min").assertIsDisplayed()
        composeRule.onNodeWithTag("hr.avg").assertIsDisplayed()
        composeRule.onNodeWithTag("hr.max").assertIsDisplayed()
    }

    @Test
    fun `given a range then the unit is printed with each figure`() {
        composeRule.setContent { HmTheme { HeartRateCardBox(ui = ui()) } }

        composeRule.onNodeWithText("50 bpm").assertIsDisplayed()
        composeRule.onNodeWithText("90 bpm").assertIsDisplayed()
        composeRule.onNodeWithText("140 bpm").assertIsDisplayed()
    }
}
