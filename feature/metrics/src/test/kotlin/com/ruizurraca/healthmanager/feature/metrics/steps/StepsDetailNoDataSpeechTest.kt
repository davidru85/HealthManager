package com.ruizurraca.healthmanager.feature.metrics.steps

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

/** A day without records must say so to a screen reader instead of saying nothing. */
@RunWith(RobolectricTestRunner::class)
class StepsDetailNoDataSpeechTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given a day without a total then the no records text is in the semantics`() {
        composeRule.setContent {
            HmTheme {
                StepsDetailScreen(
                    state =
                        MetricsUiState.Content(
                            StepsDayContent(
                                date = LocalDate.of(2026, 12, 14),
                                longDate = "Monday, 14 December",
                                total = null,
                                chart = null,
                            ),
                        ),
                    onBack = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithTag("steps.detail.total").assertTextEquals("No records")
    }
}
