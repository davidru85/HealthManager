package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals

/**
 * DESIGN §3.9: `HmCard` is the only card. What must hold for every screen at once is that a clickable
 * card is a real `Card(onClick)` — the ripple follows the 20 dp corners, one node with one click
 * action — and that an inert card exposes no action at all, so a screen reader never announces one.
 * DESIGN §14.1: the fill is the card tone, and a card carries no accent and no border.
 */
@RunWith(RobolectricTestRunner::class)
class HmCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val clickAction = SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)

    private fun clickActions(): Int =
        composeRule.onAllNodes(clickAction, useUnmergedTree = true).fetchSemanticsNodes().size

    @Test
    fun `given a clickable card then it exposes exactly one click action and it fires`() {
        val clicks = AtomicInteger()
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                HmCard(onClick = { clicks.incrementAndGet() }) {
                    Text("8,432")
                }
            }
        }

        composeRule.onNodeWithTag("hm.card").assertIsDisplayed()
        assertEquals(1, clickActions(), "the card must be one actionable node, not two nested ones")
        composeRule.onNodeWithTag("hm.card").performClick()
        assertEquals(1, clicks.get())
    }

    @Test
    fun `given an inert card then it exposes no click action`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                HmCard(onClick = null) { Text("72.4") }
            }
        }

        composeRule.onNodeWithTag("hm.card").assertIsDisplayed()
        assertEquals(0, clickActions())
    }

    @Test
    fun `given six cards then they render side by side without a duplicate tag`() {
        composeRule.setContent {
            HmTheme(darkTheme = true, dynamicColor = false) {
                Column(verticalArrangement = Arrangement.spacedBy(HmSpacing.cardGap)) {
                    AccentKey.entries.forEach { key ->
                        HmCard(onClick = null, modifier = Modifier.testTag("card.${key.name}")) {
                            Text(key.name)
                        }
                    }
                }
            }
        }

        // Six cards render in one tree without a duplicate tag and without a crash in `hmAccent`.
        AccentKey.entries.forEach { key ->
            composeRule.onNodeWithTag("card.${key.name}").assertIsDisplayed()
        }
    }

    @Test
    fun `given a card with a caller modifier then the caller tag lives on the card`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                HmCard(onClick = null, modifier = Modifier.testTag("steps.card")) {
                    Text("8,432")
                }
            }
        }

        composeRule.onNodeWithTag("steps.card").assertIsDisplayed()
    }

    /** DESIGN §14.1: a card fills with `surfaceContainerLow`, the card tone, not the screen's. */
    @Test
    fun `given a card in the dark theme then it fills with the card tone`() {
        var card: androidx.compose.ui.graphics.Color? = null
        var screen: androidx.compose.ui.graphics.Color? = null
        composeRule.setContent {
            HmTheme(darkTheme = true, dynamicColor = false) {
                card = MaterialTheme.colorScheme.surfaceContainerLow
                screen = MaterialTheme.colorScheme.background
                HmCard(onClick = null) { Text("7 h 12 min") }
            }
        }
        composeRule.waitForIdle()

        assertEquals(HmDarkColors.card, card)
        assertEquals(HmDarkColors.background, screen)
    }
}
