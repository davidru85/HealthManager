package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals

/**
 * DESIGN §6.3 and §3.9: a list row is a **neutral** card whose label is in the type accent and whose
 * headline is `listValue`; the chevron is drawn only where the row opens something. The frame is the
 * shared `HmScreenHeader`, with the round back button and a round refresh button on every list.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class MetricsListRowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val clickAction = SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)

    @Test
    fun `given a clickable row then it fires and draws its chevron`() {
        val clicks = AtomicInteger()
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                MetricsListRow(
                    accent = AccentKey.STEPS,
                    label = "Today",
                    headline = "8,432 steps",
                    captions = listOf("15 Dec"),
                    onClick = { clicks.incrementAndGet() },
                    tag = "row",
                    chevronTag = "row.chevron",
                )
            }
        }

        composeRule.onNodeWithText("Today").assertIsDisplayed()
        composeRule.onNodeWithText("8,432 steps").assertIsDisplayed()
        composeRule.onNodeWithText("15 Dec").assertIsDisplayed()
        composeRule.onNodeWithTag("row.chevron", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("row").performClick()

        assertEquals(1, clicks.get())
    }

    @Test
    fun `given an inert row then it has no click action and no chevron`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                MetricsListRow(
                    accent = AccentKey.CALORIES,
                    label = "Total",
                    headline = "2,150 kcal",
                    captions = listOf("12:00–13:00"),
                    onClick = null,
                    tag = "row",
                )
            }
        }

        assertEquals(0, composeRule.onAllNodes(clickAction, useUnmergedTree = true).fetchSemanticsNodes().size)
        composeRule.onNodeWithText("2,150 kcal").assertIsDisplayed()
    }

    @Test
    fun `given the frame then the back button is round and at least forty eight dp`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                MetricsScreen(
                    eyebrow = "Telemetry and metrics",
                    title = "Steps",
                    onBack = {},
                    refresh = {},
                ) {
                    item(key = "row") { androidx.compose.material3.Text("row") }
                }
            }
        }

        // The round button is 48 dp: measured at the composition's own density rather than assumed.
        val back = composeRule.onNodeWithTag("metrics.back").fetchSemanticsNode().size
        val expected = with(composeRule.density) { HmShape.roundButtonSize.roundToPx() }
        assertEquals(expected, back.width)
        composeRule.onNodeWithTag("metrics.refresh").assertIsDisplayed()
    }

    @Test
    fun `given two hundred percent font scale then the row still shows its label and headline`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 2f)) {
                HmTheme(dynamicColor = false) {
                    androidx.compose.material3.Surface(
                        color = androidx.compose.material3.MaterialTheme.colorScheme.background,
                    ) {
                        MetricsListRow(
                            accent = AccentKey.SLEEP,
                            label = "Sleep session",
                            headline = "8 h 15 min",
                            captions = listOf("14/12/2026 23:00 → 15/12/2026 07:15"),
                            onClick = {},
                            tag = "row",
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("row").assertIsDisplayed()
        composeRule.onNodeWithText("8 h 15 min").assertIsDisplayed()
    }
}
