package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * DESIGN §14.6: a round icon button is a 48 dp circle with a `surfaceContainerHigh` fill, a 20 dp icon
 * and **no ring**. It is the header's only action surface, so a 44 dp button or a disabled one that
 * still answers a tap is a defect every screen would inherit.
 */
@RunWith(RobolectricTestRunner::class)
class HmRoundIconButtonTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val clickAction = SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)

    private fun render(
        enabled: Boolean = true,
        onClick: () -> Unit = {},
    ) {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                HmRoundIconButton(
                    icon = painterResource(R.drawable.ic_refresh),
                    contentDescription = "Refresh",
                    onClick = onClick,
                    enabled = enabled,
                    modifier =
                        androidx.compose.ui.Modifier
                            .testTag("button"),
                )
            }
        }
    }

    @Test
    fun `given a round button then it is a forty eight dp circle`() {
        render()

        val bounds = composeRule.onNodeWithTag("button").getUnclippedBoundsInRoot()

        assertEquals(HmShape.roundButtonSize, bounds.width)
        assertEquals(HmShape.roundButtonSize, bounds.height)
        assertTrue(bounds.width >= 48.dp, "the touch target must reach 48 dp, was ${bounds.width}")
    }

    @Test
    fun `given a round button then it exposes one click action and it fires`() {
        val clicks = AtomicInteger()
        render(onClick = { clicks.incrementAndGet() })

        composeRule.onAllNodes(clickAction, useUnmergedTree = true).fetchSemanticsNodes().let {
            assertEquals(1, it.size, "the button must be one actionable node")
        }
        composeRule.onNodeWithContentDescription("Refresh").assertIsDisplayed()
        composeRule.onNodeWithTag("button").performClick()

        assertEquals(1, clicks.get())
    }

    @Test
    fun `given a disabled round button then it exposes no click action`() {
        render(enabled = false)

        val actions = composeRule.onAllNodes(clickAction, useUnmergedTree = true).fetchSemanticsNodes()

        assertEquals(0, actions.size)
    }

    /** DESIGN §14.6: the fill is the control tone, and there is no ring to test. */
    @Test
    fun `given the theme then the fill is surfaceContainerHigh`() {
        var expected: Color? = null
        var actual: Color? = null
        composeRule.setContent {
            HmTheme(darkTheme = true, dynamicColor = false) {
                expected = MaterialTheme.colorScheme.surfaceContainerHigh
                actual = HmRoundIconButton.fillColor(MaterialTheme.colorScheme)
            }
        }
        composeRule.waitForIdle()

        assertEquals(expected, actual)
        assertEquals(HmDarkColors.control, actual)
    }
}
