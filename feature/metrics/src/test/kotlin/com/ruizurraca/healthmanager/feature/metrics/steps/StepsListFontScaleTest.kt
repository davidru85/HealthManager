package com.ruizurraca.healthmanager.feature.metrics.steps

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** ADR-021: the list must remain usable at 200 % font scale, which is a render assertion, not an sp value. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class StepsListFontScaleTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given two hundred percent font scale then the rows and the value still display`() {
        val today = LocalDate.of(2026, 12, 15)
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2.0f, fontScale = 2.0f)) {
                HmTheme {
                    StepsListScreen(
                        state =
                            MetricsUiState.Content(
                                StepsListContent(
                                    rows = listOf(StepsListRow(today, StepDayLabel.Today, "12,345", "15 Dec")),
                                    phase = TypePhase.UP_TO_DATE,
                                    importProgress = null,
                                    lastSuccessAt = null,
                                ),
                            ),
                        onBack = {},
                        onRefresh = {},
                        onGrant = {},
                        onOpenDay = {},
                    )
                }
            }
        }

        composeRule.onNodeWithTag("steps.list.row.2026-12-15").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.title").assertIsDisplayed()
        composeRule.onNodeWithTag("steps.list.refresh").assertIsDisplayed()
    }
}
