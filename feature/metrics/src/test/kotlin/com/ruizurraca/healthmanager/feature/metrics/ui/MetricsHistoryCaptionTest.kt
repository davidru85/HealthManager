package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.ImportProgress
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** ADR-030: a list whose type is importing says how far the year has got, and only then. */
@RunWith(RobolectricTestRunner::class)
class MetricsHistoryCaptionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(progress: ImportProgress?) {
        composeRule.setContent {
            HmTheme {
                MetricsScreen(
                    eyebrow = "Telemetry and metrics",
                    title = "Steps",
                    onBack = {},
                    historyProgress = progress,
                ) {
                    item(key = "row") { Text("row") }
                }
            }
        }
    }

    @Test
    fun `given progress then the caption names both numbers`() {
        render(ImportProgress(completedBlocks = 3, totalBlocks = 53))

        composeRule.onNodeWithTag("metrics.history").assertIsDisplayed()
        composeRule.onNodeWithText("Loading history: 3 of 53 weeks").assertIsDisplayed()
    }

    @Test
    fun `given no progress then there is no caption`() {
        render(null)

        composeRule.onNodeWithTag("metrics.history").assertDoesNotExist()
    }
}
