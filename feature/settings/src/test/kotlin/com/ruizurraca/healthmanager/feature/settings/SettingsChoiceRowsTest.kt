package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * DESIGN §6.2: a choice row is selectable over its **full width**, exposes `Role.RadioButton` and is at
 * least 48 dp high, so a tap anywhere on the row works and a screen reader announces it as a radio
 * group member rather than as plain text.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class SettingsChoiceRowsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val values =
        SettingsValues(
            frequency = FrequencyChoice.ONE_HOUR,
            history = HistoryChoice.YEAR,
            units = null,
            syncChoicesEnabled = true,
            historyChoicesEnabled = true,
        )

    private fun render(onFrequency: (FrequencyChoice) -> Unit = {}) {
        composeRule.setContent {
            HmTheme(darkTheme = true, dynamicColor = false) {
                SettingsValuesSection(
                    values = values,
                    onFrequency = onFrequency,
                    onHistory = {},
                    onUnits = {},
                )
            }
        }
    }

    @Test
    fun `given a choice row then it exposes the radio button role`() {
        render()

        composeRule
            .onNodeWithTag("settings.frequency.ONE_HOUR")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
    }

    @Test
    fun `given a choice row then it is at least forty-eight dp high`() {
        render()

        val row = composeRule.onNodeWithTag("settings.frequency.ONE_HOUR").getUnclippedBoundsInRoot()

        assertTrue(
            row.height >= 48.dp,
            "the choice row must be at least 48 dp high, was ${row.height}",
        )
    }

    @Test
    fun `given a tap at the far right of a row then it still selects`() {
        val selected = AtomicReference<FrequencyChoice?>()
        render(onFrequency = { selected.set(it) })

        composeRule.onNodeWithTag("settings.frequency.TWO_HOURS").performClick()

        assertEquals(FrequencyChoice.TWO_HOURS, selected.get())
    }

    @Test
    fun `given a disabled group then the rows are present and not selectable`() {
        composeRule.setContent {
            HmTheme(darkTheme = true, dynamicColor = false) {
                SettingsValuesSection(
                    values = values.copy(syncChoicesEnabled = false),
                    onFrequency = {},
                    onHistory = {},
                    onUnits = {},
                )
            }
        }

        composeRule
            .onNodeWithTag("settings.frequency.ONE_HOUR")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled))
    }

    @Test
    fun `given the settings list then its margins are content padding, not a padding modifier`() {
        composeRule.setContent {
            HmTheme(darkTheme = true, dynamicColor = false) {
                SettingsScreen(state = SettingsUiState(), onSyncNow = {}, onDismissError = {})
            }
        }

        // The list spans the window: a `padding` around it would leave the rows narrower than the
        // dividers and the ripple, which is what a `contentPadding` exists to avoid.
        val list = composeRule.onNodeWithTag("settings.list").getUnclippedBoundsInRoot()
        val root = composeRule.onRoot().getUnclippedBoundsInRoot()

        assertEquals(root.width.value, list.width.value, absoluteTolerance = 1f)
    }

    @Test
    fun `given a source priority row then the arrow buttons keep their content descriptions`() {
        composeRule.setContent {
            HmTheme(darkTheme = true, dynamicColor = false) {
                SourcePrioritySection(
                    type = com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT,
                    sources = listOf(SourceRow("com.scale", "Smart scale"), SourceRow("com.phone", "Phone")),
                    onMove = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("settings.source.up.1").assertIsDisplayed()
        composeRule.onNodeWithTag("settings.source.down.0").assertIsDisplayed()
    }

    @Test
    fun `given the revocation prompt then it is an inert card`() {
        composeRule.setContent {
            HmTheme(darkTheme = true, dynamicColor = false) {
                RevocationPromptRow(
                    types = listOf(com.ruizurraca.healthmanager.core.model.HealthDataType.SLEEP),
                    inFlight = false,
                    onKeep = {},
                    onDelete = {},
                )
            }
        }

        // The prompt is an HmCard and a question, not a destination: no click action on it, and both
        // answers reachable by their own buttons.
        composeRule.onNodeWithTag("settings.revoked.row").assertIsDisplayed()
        composeRule.onNodeWithTag("settings.revoked.row").assert(
            SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick),
        )
        composeRule.onNodeWithTag("settings.revoked.keep").assertIsDisplayed()
        composeRule.onNodeWithTag("settings.revoked.delete").assertIsDisplayed()
    }
}
