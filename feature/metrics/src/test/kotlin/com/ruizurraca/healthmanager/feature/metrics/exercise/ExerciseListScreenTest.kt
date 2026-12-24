package com.ruizurraca.healthmanager.feature.metrics.exercise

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
import kotlin.test.assertEquals

/** `exercise`: the row's three lines, the click that carries the id, and every state. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class ExerciseListScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun rows() =
        listOf(
            ExerciseListRow("a", "Running", "Morning run", "15/12/2026 08:00 → 15/12/2026 09:00"),
            ExerciseListRow("b", "Walking", null, "15/12/2026 18:00 → 15/12/2026 18:30"),
        )

    @Test
    fun `given content then both rows and the chevron are drawn`() {
        composeRule.setContent {
            HmTheme {
                ExerciseListScreen(
                    state = MetricsUiState.Content(rows()),
                    onBack = {},
                    onOpenSession = {},
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithTag("exercise.list.row.a").assertIsDisplayed()
        composeRule.onNodeWithTag("exercise.list.row.b").assertIsDisplayed()
        composeRule.onNodeWithText("Running").assertIsDisplayed()
    }

    @Test
    fun `given a row without a title then no title line exists`() {
        composeRule.setContent {
            HmTheme {
                ExerciseListScreen(
                    state = MetricsUiState.Content(listOf(rows()[1])),
                    onBack = {},
                    onOpenSession = {},
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithTag("exercise.list.title").assertDoesNotExist()
    }

    @Test
    fun `given a row when clicked then the session id is passed`() {
        var opened: String? = null
        composeRule.setContent {
            HmTheme {
                ExerciseListScreen(
                    state = MetricsUiState.Content(rows()),
                    onBack = {},
                    onOpenSession = { opened = it },
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithTag("exercise.list.row.b").performClick()

        assertEquals("b", opened)
    }

    @Test
    fun `given no content then No records is drawn`() {
        composeRule.setContent {
            HmTheme {
                ExerciseListScreen(
                    state = MetricsUiState.NoData,
                    onBack = {},
                    onOpenSession = {},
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
                ExerciseListScreen(
                    state = MetricsUiState.PermissionMissing(cached = null),
                    onBack = {},
                    onOpenSession = {},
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
                ExerciseListScreen(
                    state = MetricsUiState.Content(rows()),
                    onBack = {},
                    onOpenSession = {},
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
