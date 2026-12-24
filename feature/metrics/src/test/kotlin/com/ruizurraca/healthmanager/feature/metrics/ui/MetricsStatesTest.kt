package com.ruizurraca.healthmanager.feature.metrics.ui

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

/** The non-content states: skeleton, empty, permission, banner. */
@RunWith(RobolectricTestRunner::class)
class MetricsStatesTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given the skeleton then it draws no progress indicator`() {
        composeRule.setContent { HmTheme { MetricsSkeletonCard() } }

        composeRule.onNodeWithTag("metrics.skeleton").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.progress").assertDoesNotExist()
    }

    @Test
    fun `given no records then the line is shown`() {
        composeRule.setContent { HmTheme { MetricsNoRecords() } }

        composeRule.onNodeWithTag("metrics.no_records").assertIsDisplayed()
        composeRule.onNodeWithText("No records").assertIsDisplayed()
    }

    @Test
    fun `given permission missing then the caption and button are shown`() {
        composeRule.setContent { HmTheme { MetricsPermission(onGrant = {}) } }

        composeRule.onNodeWithTag("metrics.permission").assertIsDisplayed()
        composeRule.onNodeWithText("Permission needed").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.grant").assertIsDisplayed()
    }

    @Test
    fun `given the grant button when clicked then onGrant fires once`() {
        val clicks = AtomicInteger()
        composeRule.setContent { HmTheme { MetricsPermission(onGrant = { clicks.incrementAndGet() }) } }

        composeRule.onNodeWithTag("metrics.grant").performClick()

        assertEquals(1, clicks.get())
    }

    @Test
    fun `given a banner with an action then both render and the action fires`() {
        val clicks = AtomicInteger()
        composeRule.setContent {
            HmTheme {
                MetricsBanner(
                    text = "Could not refresh.",
                    actionLabel = "Retry",
                    onAction = { clicks.incrementAndGet() },
                )
            }
        }

        composeRule.onNodeWithTag("metrics.banner").assertIsDisplayed()
        composeRule.onNodeWithText("Could not refresh.").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.banner_action").performClick()

        assertEquals(1, clicks.get())
    }

    @Test
    fun `given a banner with no action then no action button is drawn`() {
        composeRule.setContent { HmTheme { MetricsBanner(text = "Could not refresh.") } }

        composeRule.onNodeWithTag("metrics.banner_action").assertDoesNotExist()
    }
}
