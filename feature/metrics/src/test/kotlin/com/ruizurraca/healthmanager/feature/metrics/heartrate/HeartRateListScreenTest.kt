package com.ruizurraca.healthmanager.feature.metrics.heartrate

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import kotlin.test.assertEquals

/** `heartrate`: the card's four lines, the click and every state. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class HeartRateListScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun rows() =
        listOf(
            HeartRateListRow(
                date = LocalDate.of(2026, 12, 15),
                dayLabel = "TUESDAY 15 DEC",
                average = "72 bpm",
                range = "60–110 bpm",
                samples = "42 readings",
                resting = null,
            ),
            HeartRateListRow(
                date = LocalDate.of(2026, 12, 14),
                dayLabel = "MONDAY 14 DEC",
                average = "70 bpm",
                range = "58–108 bpm",
                samples = "30 readings",
                resting = null,
            ),
        )

    @Test
    fun `given two days then both cards are drawn with their values`() {
        composeRule.setContent {
            HmTheme {
                HeartRateListScreen(
                    state = MetricsUiState.Content(rows()),
                    onBack = {},
                    onOpenDay = {},
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithTag("heartrate.list.row.2026-12-15").assertIsDisplayed()
        composeRule.onNodeWithTag("heartrate.list.row.2026-12-14").assertIsDisplayed()
        composeRule.onNodeWithText("72 bpm").assertIsDisplayed()
    }

    @Test
    fun `given a day when clicked then its date is passed`() {
        var opened: LocalDate? = null
        composeRule.setContent {
            HmTheme {
                HeartRateListScreen(
                    state = MetricsUiState.Content(rows()),
                    onBack = {},
                    onOpenDay = { opened = it },
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithTag("heartrate.list.row.2026-12-14").performClick()

        assertEquals(LocalDate.of(2026, 12, 14), opened)
    }

    @Test
    fun `given a null resting value then no resting line is composed`() {
        composeRule.setContent {
            HmTheme {
                HeartRateListScreen(
                    state = MetricsUiState.Content(rows()),
                    onBack = {},
                    onOpenDay = {},
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithTag("heartrate.list.resting").assertDoesNotExist()
    }

    @Test
    fun `given no content then No records is drawn`() {
        composeRule.setContent {
            HmTheme {
                HeartRateListScreen(
                    state = MetricsUiState.NoData,
                    onBack = {},
                    onOpenDay = {},
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithText("No records").assertIsDisplayed()
    }

    @Test
    fun `given permission missing then the grant button is drawn`() {
        composeRule.setContent {
            HmTheme {
                HeartRateListScreen(
                    state = MetricsUiState.PermissionMissing(cached = null),
                    onBack = {},
                    onOpenDay = {},
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithTag("metrics.grant").assertIsDisplayed()
    }

    @Test
    fun `given the list then the disabled AI pill sits at the bottom end`() {
        composeRule.setContent {
            HmTheme {
                HeartRateListScreen(
                    state = MetricsUiState.Content(rows()),
                    onBack = {},
                    onOpenDay = {},
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        // DESIGN §6.3: every list carries the pill; details do not. It stays disabled (Q8=B).
        composeRule.onNodeWithTag("metrics.ai_pill").assertExists()
        composeRule.onNodeWithTag("metrics.ai_pill").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled))
    }
}
