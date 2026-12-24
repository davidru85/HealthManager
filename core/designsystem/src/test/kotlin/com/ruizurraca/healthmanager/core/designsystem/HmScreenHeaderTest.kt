package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * DESIGN §3.9 and QA-015: the title always takes its own full-width row. Sharing the row with the
 * actions left it the leftover width, and at 200 % font scale it broke inside a word ("Healt / h /
 * Mana / ger"), so the measured width of the title node is the assertion.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class HmScreenHeaderTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    @Test
    fun `given a null eyebrow then nothing is drawn above the title`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                HmScreenHeader(eyebrow = null, title = "Settings")
            }
        }

        composeRule.onNodeWithTag("hm.header.eyebrow").assertDoesNotExist()
        composeRule.onNodeWithTag("hm.header.title").assertIsDisplayed()
    }

    @Test
    fun `given a leading button and actions then they share the first row`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                HmScreenHeader(
                    eyebrow = "Telemetry and metrics",
                    title = "Steps",
                    leading = {
                        HmRoundIconButton(
                            icon =
                                androidx.compose.ui.res
                                    .painterResource(R.drawable.ic_back),
                            contentDescription = "Back",
                            onClick = {},
                            modifier = Modifier.testTag("preview.leading"),
                        )
                    },
                    actions = {
                        HmRoundIconButton(
                            icon =
                                androidx.compose.ui.res
                                    .painterResource(R.drawable.ic_refresh),
                            contentDescription = "Refresh",
                            onClick = {},
                            modifier = Modifier.testTag("preview.action"),
                        )
                    },
                )
            }
        }

        val leading = composeRule.onNodeWithTag("preview.leading").getUnclippedBoundsInRoot()
        val action = composeRule.onNodeWithTag("preview.action").getUnclippedBoundsInRoot()

        assertEquals(leading.top, action.top, "the two buttons must sit on the same row")
        assertTrue(action.left > leading.left, "the actions go after the leading button")
    }

    @Test
    fun `given actions and no leading then the eyebrow shares their row`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                HmScreenHeader(
                    eyebrow = "My health today",
                    title = "Health Manager",
                    actions = {
                        HmRoundIconButton(
                            icon =
                                androidx.compose.ui.res
                                    .painterResource(R.drawable.ic_refresh),
                            contentDescription = "Refresh",
                            onClick = {},
                            modifier = Modifier.testTag("preview.action"),
                        )
                    },
                )
            }
        }

        val eyebrow = composeRule.onNodeWithTag("hm.header.eyebrow").getUnclippedBoundsInRoot()
        val action = composeRule.onNodeWithTag("preview.action").getUnclippedBoundsInRoot()

        // Same row: the two nodes overlap vertically. Their tops differ because the row centres a
        // small eyebrow against a 48 dp button.
        assertTrue(
            eyebrow.top < action.bottom && eyebrow.bottom > action.top,
            "without a leading button the eyebrow takes the row",
        )
    }

    @Test
    fun `given the header then the title spans the full width on its own row`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                HmScreenHeader(
                    eyebrow = "Telemetry and metrics",
                    title = "Health Manager",
                    modifier = Modifier.testTag("header"),
                    actions = {
                        HmRoundIconButton(
                            icon =
                                androidx.compose.ui.res
                                    .painterResource(R.drawable.ic_refresh),
                            contentDescription = "Refresh",
                            onClick = {},
                        )
                    },
                )
            }
        }

        val header = composeRule.onNodeWithTag("header").getUnclippedBoundsInRoot()
        val title = composeRule.onNodeWithTag("hm.header.title").getUnclippedBoundsInRoot()

        assertEquals(header.width, title.width)
        assertTrue(
            title.top >= header.top + HmShape.roundButtonSize,
            "the title starts below row one",
        )
    }

    @Test
    fun `given the header then the title is a heading`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                HmScreenHeader(eyebrow = null, title = "Settings")
            }
        }

        val titles = composeRule.onAllNodes(heading, useUnmergedTree = true).fetchSemanticsNodes()

        assertEquals(1, titles.size)
    }

    @Test
    fun `given two hundred percent font scale then the title keeps its full width`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 2f)) {
                HmTheme(dynamicColor = false) {
                    HmScreenHeader(
                        eyebrow = "My health today",
                        title = "Health Manager",
                        modifier = Modifier.testTag("header"),
                        actions = {
                            HmRoundIconButton(
                                icon =
                                    androidx.compose.ui.res
                                        .painterResource(R.drawable.ic_refresh),
                                contentDescription = "Refresh",
                                onClick = {},
                            )
                        },
                    )
                }
            }
        }

        val header = composeRule.onNodeWithTag("header").getUnclippedBoundsInRoot()
        val title = composeRule.onNodeWithTag("hm.header.title").getUnclippedBoundsInRoot()

        assertEquals(header.width, title.width)
        assertTrue(title.height > 0.dp)
    }
}
