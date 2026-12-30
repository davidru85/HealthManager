package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypePhase
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

/** Every row state and the button's two states, by tag, as the design names them. */
@RunWith(RobolectricTestRunner::class)
class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun state(
        rows: List<SyncRowUiState> = listOf(row(SyncRowDetail.LastSynced(AgeCopy.Minutes(5)))),
        canSyncNow: Boolean = true,
        error: SettingsError? = null,
    ) = SettingsUiState(rows = rows, canSyncNow = canSyncNow, error = error)

    private fun row(
        detail: SyncRowDetail,
        isRunning: Boolean = false,
        type: HealthDataType = HealthDataType.STEPS,
    ) = SyncRowUiState(
        type = type,
        phase = TypePhase.UP_TO_DATE,
        detail = detail,
        isRunning = isRunning,
    )

    private fun render(
        state: SettingsUiState,
        onSyncNow: () -> Unit = {},
        onDismissError: () -> Unit = {},
    ) {
        composeRule.setContent { HmTheme { SettingsScreen(state, onSyncNow, onDismissError) } }
    }

    @Test
    fun `given rows then each row is tagged by its type`() {
        // A Compose rule sets content once per test, so the six tags are checked in one render,
        // in a plain Column-like list the test scrolls through rather than a LazyColumn.
        render(state(rows = HealthDataType.entries.map { row(SyncRowDetail.NeverSynced, type = it) }))

        HealthDataType.entries.forEach { type ->
            // A LazyColumn composes only what is on screen, so each row is scrolled to first.
            composeRule
                .onNodeWithTag("settings.list")
                .performScrollToNode(hasTestTag("settings.sync_row.${type.name}"))
            composeRule.onNodeWithTag("settings.sync_row.${type.name}").assertIsDisplayed()
        }
    }

    @Test
    fun `given idle then sync now is enabled and calls back once`() {
        var clicks = 0
        render(state(), onSyncNow = { clicks++ })

        composeRule.onNodeWithTag("settings.sync_now_button").assertIsEnabled().performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun `given running then the button is disabled`() {
        render(state(canSyncNow = false))

        composeRule.onNodeWithTag("settings.sync_now_button").assertIsNotEnabled()
    }

    @Test
    fun `given every detail then the matching copy is shown`() {
        val cases =
            mapOf(
                SyncRowDetail.PermissionNeeded to "Permission needed",
                SyncRowDetail.Syncing to "Syncing…",
                SyncRowDetail.Failed(FailureCopy.QUOTA) to "Health Connect is busy",
                // The age is now part of the line: "Last synced" alone hid how old the data was.
                SyncRowDetail.LastSynced(AgeCopy.JustNow) to "Just now",
                SyncRowDetail.NeverSynced to "Not synced yet",
            )

        // Distinct types: two rows of the same type would collide on the LazyColumn key.
        render(
            state(
                rows =
                    cases.keys.mapIndexed {
                        index,
                        detail,
                        ->
                        row(detail, type = HealthDataType.entries[index])
                    },
            ),
        )
        cases.values.forEach { copy ->
            // Only the composed rows exist in a LazyColumn, so each copy is scrolled into view.
            composeRule.onNodeWithTag("settings.list").performScrollToNode(hasText(copy, substring = true))
            composeRule.onNodeWithText(copy, substring = true).assertIsDisplayed()
        }
    }

    @Test
    fun `given an error then it is shown with rows still visible and can be dismissed`() {
        var dismissed = 0
        render(state(error = SettingsError.SYNC_FAILED), onDismissError = { dismissed++ })

        composeRule.onNodeWithTag("settings.error").assertIsDisplayed()
        composeRule.onNodeWithTag("settings.sync_row.STEPS").assertIsDisplayed()

        composeRule.onNodeWithText("Dismiss").performClick()
        assertEquals(1, dismissed)
    }

    /**
     * DESIGN §14.7: the sections run Sync, Sync frequency, Data, Access and Privacy, and "Sync
     * frequency" is a heading of its own — the string `settings_frequency`, now an eyebrow instead of a
     * label inside the sync card.
     */
    @Test
    @org.robolectric.annotation.Config(qualifiers = "w411dp-h2400dp-xhdpi")
    fun `given settings then each section heading is present in order`() {
        render(state())

        val headings =
            listOf(
                "settings.heading.sync",
                "settings.heading.frequency",
                "settings.heading.data",
                "settings.heading.access",
                "settings.heading.privacy",
            )
        // Tall enough that every section is composed at once, so the coordinates are comparable.
        val tops =
            headings.map { tag ->
                composeRule
                    .onNodeWithTag(tag)
                    .assertIsDisplayed()
                    .fetchSemanticsNode()
                    .boundsInRoot.top
            }

        assertEquals(tops.sorted(), tops)
        assertEquals(headings.size, tops.distinct().size)
    }

    @Test
    fun `given a permission row then the permission copy wins`() {
        render(
            state(
                rows =
                    listOf(
                        SyncRowUiState(
                            type = HealthDataType.STEPS,
                            phase = TypePhase.PERMISSION_MISSING,
                            detail = SyncRowDetail.PermissionNeeded,
                            isRunning = true,
                        ),
                    ),
            ),
        )

        composeRule.onNodeWithText("Permission needed").assertIsDisplayed()
    }
}
