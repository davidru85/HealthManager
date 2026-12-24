package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals
import com.ruizurraca.healthmanager.core.designsystem.R as DsR

/** The frame every screen inherits: what it shows, in what order, and what it lets the user do. */
@RunWith(RobolectricTestRunner::class)
class MetricsScaffoldTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(
        trailing: Boolean = false,
        progress: Boolean = false,
        freshness: MetricsFreshness? = null,
        pill: Boolean = false,
        onBack: () -> Unit = {},
    ) {
        composeRule.setContent {
            HmTheme {
                MetricsScreen(
                    eyebrow = "Telemetry and metrics",
                    title = "Steps",
                    onBack = onBack,
                    trailing =
                        if (!trailing) {
                            null
                        } else {
                            {
                                IconButton(onClick = {}, modifier = Modifier.testTag("metrics.refresh")) {
                                    Icon(painterResource(DsR.drawable.ic_refresh), contentDescription = null)
                                }
                            }
                        },
                    progress = progress,
                    freshness = freshness,
                    pill =
                        if (!pill) {
                            null
                        } else {
                            { AiPill() }
                        },
                ) {
                    item(key = "row") { Text("row") }
                }
            }
        }
    }

    @Test
    fun `given the screen when it draws then the eyebrow and the title are shown`() {
        render()

        composeRule.onNodeWithTag("metrics.eyebrow").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.title").assertIsDisplayed()
        composeRule.onNodeWithText("Steps").assertIsDisplayed()
    }

    @Test
    fun `given the screen when drawing then the back button is shown`() {
        render()

        composeRule.onNodeWithTag("metrics.back").assertIsDisplayed()
    }

    @Test
    fun `given the back button when clicked once then the callback fires exactly once`() {
        val clicks = AtomicInteger()
        render(onBack = { clicks.incrementAndGet() })

        composeRule.onNodeWithTag("metrics.back").performClick()

        assertEquals(1, clicks.get())
    }

    @Test
    fun `given no trailing action when drawing then no refresh button exists`() {
        render(trailing = false)

        composeRule.onNodeWithTag("metrics.refresh").assertDoesNotExist()
    }

    @Test
    fun `given a trailing action when drawing then the refresh button exists`() {
        render(trailing = true)

        composeRule.onNodeWithTag("metrics.refresh").assertIsDisplayed()
    }

    @Test
    fun `given progress false when drawing then no progress bar is composed`() {
        render(progress = false)

        composeRule.onNodeWithTag("metrics.progress").assertDoesNotExist()
    }

    @Test
    fun `given progress true when drawing then the progress bar is shown`() {
        render(progress = true)

        composeRule.onNodeWithTag("metrics.progress").assertIsDisplayed()
    }

    @Test
    fun `given a fresh line when drawing then it renders its own text`() {
        render(freshness = MetricsFreshness(text = "Updated 3 h ago", isStale = false))

        composeRule.onNodeWithTag("metrics.freshness").assertIsDisplayed()
        composeRule.onNodeWithText("Updated 3 h ago").assertIsDisplayed()
    }

    @Test
    fun `given a stale line when drawing then it still renders its text`() {
        render(freshness = MetricsFreshness(text = "Updated 2 d ago", isStale = true))

        composeRule.onNodeWithTag("metrics.freshness").assertIsDisplayed()
        composeRule.onNodeWithText("Updated 2 d ago").assertIsDisplayed()
    }

    @Test
    fun `given no pill when drawing then the AI pill is absent`() {
        render(pill = false)

        composeRule.onNodeWithTag("metrics.ai_pill").assertDoesNotExist()
    }

    @Test
    fun `given a pill when drawing then it is present`() {
        render(pill = true)

        composeRule.onNodeWithTag("metrics.ai_pill").assertIsDisplayed()
    }
}
