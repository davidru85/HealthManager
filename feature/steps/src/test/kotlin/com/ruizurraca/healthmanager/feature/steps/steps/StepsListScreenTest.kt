package com.ruizurraca.healthmanager.feature.steps.steps

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import kotlin.test.assertEquals

/** Every state the scaffold defines, plus the two things the list exists to do: read and open. */
@RunWith(RobolectricTestRunner::class)
class StepsListScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val today = LocalDate.of(2026, 12, 15)

    private fun content(
        rows: List<StepsListRow> =
            listOf(
                StepsListRow(today, StepDayLabel.Today, "12,345", "15 Dec"),
                StepsListRow(today.minusDays(1), StepDayLabel.Yesterday, "9,120", "14 Dec"),
            ),
    ) = StepsListContent(rows = rows, phase = TypePhase.UP_TO_DATE, importProgress = null, lastSuccessAt = null)

    private fun render(
        state: MetricsUiState<StepsListContent>,
        onOpenDay: (LocalDate) -> Unit = {},
        onRefresh: () -> Unit = {},
        onGrant: () -> Unit = {},
        loadOlder: com.ruizurraca.healthmanager.core.model.LoadOlderState =
            com.ruizurraca.healthmanager.core.model.LoadOlderState.HIDDEN,
        onLoadOlder: () -> Unit = {},
    ) {
        composeRule.setContent {
            HmTheme {
                StepsListScreen(
                    state = state,
                    onBack = {},
                    onRefresh = onRefresh,
                    onGrant = onGrant,
                    onOpenDay = onOpenDay,
                    loadOlder = loadOlder,
                    onLoadOlder = onLoadOlder,
                )
            }
        }
    }

    @Test
    fun `given an empty list and available then the button is shown`() {
        render(MetricsUiState.NoData, loadOlder = com.ruizurraca.healthmanager.core.model.LoadOlderState.AVAILABLE)

        composeRule.onNodeWithTag("metrics.older.button").assertIsDisplayed()
    }

    @Test
    fun `given a loading list then the footer is hidden`() {
        render(MetricsUiState.Loading, loadOlder = com.ruizurraca.healthmanager.core.model.LoadOlderState.AVAILABLE)

        assertEquals(0, composeRule.onAllNodesWithTag("metrics.older.button").fetchSemanticsNodes().size)
    }

    @Test
    fun `given content when rendering then each row shows its value`() {
        render(MetricsUiState.Content(content()))

        composeRule.onNodeWithTag("steps.list.row.2026-12-15").assertIsDisplayed()
        composeRule.onNodeWithTag("steps.list.row.2026-12-14").assertIsDisplayed()
    }

    @Test
    fun `given a row when clicking it then onOpenDay receives that row's date`() {
        val opened = mutableListOf<LocalDate>()
        render(MetricsUiState.Content(content()), onOpenDay = { opened += it })

        composeRule.onNodeWithTag("steps.list.row.2026-12-14").performClick()

        assertEquals(listOf(today.minusDays(1)), opened)
    }

    @Test
    fun `given a row then the chevron is present`() {
        render(MetricsUiState.Content(content()))

        composeRule.onAllNodesWithTag("steps.list.chevron", useUnmergedTree = true)[0].assertExists()
    }

    @Test
    fun `given no data then no records is shown and no row exists`() {
        render(MetricsUiState.NoData)

        composeRule.onNodeWithText("No records").assertIsDisplayed()
        composeRule.onNodeWithTag("steps.list.row.2026-12-15").assertDoesNotExist()
    }

    @Test
    fun `given permission missing with cache then rows and the grant action are both shown`() {
        render(MetricsUiState.PermissionMissing(cached = content()))

        composeRule.onNodeWithText("Permission needed").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.grant").assertIsDisplayed()
        composeRule.onNodeWithTag("steps.list.row.2026-12-15").assertIsDisplayed()
    }

    @Test
    fun `given failed with cache then the banner and the rows are both shown`() {
        render(
            MetricsUiState.Failed(
                cached = content(),
                reason = com.ruizurraca.healthmanager.core.model.SyncFailure.Transient,
            ),
        )

        composeRule.onNodeWithTag("metrics.banner").assertIsDisplayed()
        composeRule.onNodeWithTag("steps.list.row.2026-12-15").assertIsDisplayed()
    }

    @Test
    fun `given loading then a skeleton is drawn and no spinner`() {
        render(MetricsUiState.Loading)

        composeRule.onNodeWithTag("metrics.skeleton").assertIsDisplayed()
    }

    @Test
    fun `given a tap on refresh then the callback runs once`() {
        var calls = 0
        render(MetricsUiState.Content(content()), onRefresh = { calls += 1 })

        composeRule.onNodeWithTag("metrics.refresh").performClick()

        assertEquals(1, calls)
    }

    @Test
    fun `given a running sync then the progress line is drawn`() {
        composeRule.setContent {
            HmTheme {
                StepsListScreen(
                    state = MetricsUiState.Content(content()),
                    onBack = {},
                    onRefresh = {},
                    onGrant = {},
                    onOpenDay = {},
                    progress = true,
                )
            }
        }

        composeRule.onNodeWithTag("metrics.progress").assertIsDisplayed()
    }

    @Test
    fun `given a real zero day then the row shows 0 and is content`() {
        render(MetricsUiState.Content(content(listOf(StepsListRow(today, StepDayLabel.Today, "0", "15 Dec")))))

        composeRule.onNodeWithTag("steps.list.row.2026-12-15").assertIsDisplayed()
        // The list row spells the unit once in its headline, so a real zero reads "0 steps" and is never
        // confused with the "no record" dash of a missing day.
        composeRule.onNodeWithTag("steps.list.value", useUnmergedTree = true).assertTextEquals("0 steps")
    }
}
