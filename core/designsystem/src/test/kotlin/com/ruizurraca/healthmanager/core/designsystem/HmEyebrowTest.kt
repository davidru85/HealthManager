package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * DESIGN §3.4: an eyebrow is drawn in uppercase with tracking, but spoken in its original case. A
 * screen reader spelling `M Y   H E A L T H` over a shouted string is the reason the drawn text and the
 * spoken text are asserted separately, and why it is a heading only when the caller adds one.
 */
@RunWith(RobolectricTestRunner::class)
class HmEyebrowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    @Test
    fun `given an eyebrow then it draws uppercase and speaks the original text`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                HmEyebrow(text = "My health today", modifier = Modifier.testTag("eyebrow"))
            }
        }

        composeRule.onNodeWithText("MY HEALTH TODAY").assertIsDisplayed()

        val node = composeRule.onNodeWithTag("eyebrow").fetchSemanticsNode()
        val spoken =
            node.config
                .getOrNull(SemanticsProperties.ContentDescription)
                .orEmpty()
                .toList()

        assertEquals(listOf("My health today"), spoken)
    }

    @Test
    fun `given an eyebrow without a caller heading then it is not a heading`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                HmEyebrow(text = "Your data", modifier = Modifier.testTag("eyebrow"))
            }
        }

        val headings = composeRule.onAllNodes(heading, useUnmergedTree = true).fetchSemanticsNodes()

        assertTrue(headings.isEmpty())
    }

    @Test
    fun `given the theme then the default eyebrow colour is the gold token`() {
        assertEquals(HmDarkColors.eyebrow, HmEyebrow.defaultColor(HmExtendedColors.dark))
        assertEquals(HmLightColors.eyebrow, HmEyebrow.defaultColor(HmExtendedColors.light))
    }
}
