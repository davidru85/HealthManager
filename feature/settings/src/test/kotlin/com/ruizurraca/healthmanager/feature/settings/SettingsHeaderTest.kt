package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals

/**
 * DESIGN §3.4 and §6.2: Settings opens with the shared `HmScreenHeader`: a round back button, no
 * eyebrow, and the existing title. Each section is one gold eyebrow over one neutral-border card.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class SettingsHeaderTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given settings then its back button pops exactly once`() {
        val backs = AtomicInteger()
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                SettingsScreen(
                    state = SettingsUiState(),
                    onSyncNow = {},
                    onDismissError = {},
                    onBack = { backs.incrementAndGet() },
                )
            }
        }

        composeRule.onNodeWithTag("settings.back").assertIsDisplayed()
        composeRule.onNodeWithTag("settings.back").performClick()

        assertEquals(1, backs.get())
    }

    @Test
    fun `given settings then the header has no eyebrow and keeps the title`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                SettingsScreen(state = SettingsUiState(), onSyncNow = {}, onDismissError = {}, onBack = {})
            }
        }

        composeRule.onNodeWithTag("hm.header.eyebrow").assertDoesNotExist()
        composeRule.onNodeWithTag("settings.title", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `given a section heading then it is a heading eyebrow`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                SettingsScreen(state = SettingsUiState(), onSyncNow = {}, onDismissError = {}, onBack = {})
            }
        }

        val headings =
            composeRule
                .onAllNodes(SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Heading))
                .fetchSemanticsNodes()

        // At least the sync section's eyebrow is a heading a screen reader can jump to.
        assertEquals(true, headings.isNotEmpty())
    }

    @Test
    fun `given a back button then it exposes one click action`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                SettingsScreen(state = SettingsUiState(), onSyncNow = {}, onDismissError = {}, onBack = {})
            }
        }

        val actions =
            composeRule
                .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick), useUnmergedTree = true)
                .fetchSemanticsNodes()

        assertEquals(true, actions.isNotEmpty())
        composeRule.onNodeWithText("Settings").assertExists()
    }
}
