package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals

/**
 * DESIGN §14.6: every button is the Material button of its kind with the expressive pressed shape and at
 * least 48 dp of height, so a tap anywhere on it lands. One test per kind, because four wrappers that
 * each forget the shape is the failure four copies invite.
 */
@RunWith(RobolectricTestRunner::class)
class HmButtonsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given the button shapes then they are round at rest and medium while pressed`() {
        var pressed: androidx.compose.ui.graphics.Shape? = null
        var rest: androidx.compose.ui.graphics.Shape? = null
        var medium: androidx.compose.ui.graphics.Shape? = null
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                val shapes = hmButtonShapes()
                rest = shapes.shape
                pressed = shapes.pressedShape
                medium = MaterialTheme.shapes.medium
            }
        }
        composeRule.waitForIdle()

        assertEquals(androidx.compose.foundation.shape.CircleShape, rest)
        assertEquals(medium, pressed)
        assertEquals(
            androidx.compose.foundation.shape
                .RoundedCornerShape(12.dp),
            pressed,
        )
    }

    @Test
    fun `given a filled button then it is at least 48 dp high and fires once`() {
        val clicks = AtomicInteger()
        assertButton(tag = "hm.button", onClick = { clicks.incrementAndGet() }) {
            HmButton(
                onClick = it,
                modifier =
                    androidx.compose.ui.Modifier
                        .testTag("hm.button"),
            ) { Text("Sync now") }
        }
        assertEquals(1, clicks.get())
    }

    @Test
    fun `given a tonal button then it is at least 48 dp high and fires once`() {
        val clicks = AtomicInteger()
        assertButton(tag = "hm.tonal", onClick = { clicks.incrementAndGet() }) {
            HmTonalButton(
                onClick = it,
                modifier =
                    androidx.compose.ui.Modifier
                        .testTag("hm.tonal"),
            ) {
                Text("Load older")
            }
        }
        assertEquals(1, clicks.get())
    }

    @Test
    fun `given an outlined button then it is at least 48 dp high and fires once`() {
        val clicks = AtomicInteger()
        assertButton(tag = "hm.outlined", onClick = { clicks.incrementAndGet() }) {
            HmOutlinedButton(
                onClick = it,
                modifier =
                    androidx.compose.ui.Modifier
                        .testTag("hm.outlined"),
            ) {
                Text("Grant")
            }
        }
        assertEquals(1, clicks.get())
    }

    @Test
    fun `given a text button then it is at least 48 dp high and fires once`() {
        val clicks = AtomicInteger()
        assertButton(tag = "hm.text", onClick = { clicks.incrementAndGet() }) {
            HmTextButton(
                onClick = it,
                modifier =
                    androidx.compose.ui.Modifier
                        .testTag("hm.text"),
            ) { Text("Cancel") }
        }
        assertEquals(1, clicks.get())
    }

    private fun assertButton(
        tag: String,
        onClick: () -> Unit,
        content: @androidx.compose.runtime.Composable (() -> Unit) -> Unit,
    ) {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                Row { content(onClick) }
            }
        }
        composeRule.onNodeWithTag(tag).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag(tag).performClick()
    }
}
