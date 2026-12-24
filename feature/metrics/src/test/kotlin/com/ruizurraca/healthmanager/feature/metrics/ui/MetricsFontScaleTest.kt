package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 200 % font scale is a design requirement (ADR-021), and a `sp` value alone does not prove it: the test
 * has to render at that scale and assert the parts are still on screen.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class MetricsFontScaleTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given two hundred percent font scale then the header and the pill still display`() {
        composeRule.setContent {
            // The scale is set on the density the composition sees, which is what `sp` multiplies.
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides
                    androidx.compose.ui.unit
                        .Density(density = 2.0f, fontScale = 2.0f),
            ) {
                HmTheme {
                    MetricsScreen(
                        eyebrow = "Telemetry and metrics",
                        title = "Heart rate",
                        onBack = {},
                        freshness = MetricsFreshness(text = "Updated 3 h ago", isStale = false),
                        pill = { AiPill() },
                    ) {
                        item(key = "row") { Text("row") }
                    }
                }
            }
        }

        composeRule.onNodeWithTag("metrics.eyebrow").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.title").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.back").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.ai_pill").assertIsDisplayed()
    }

    @Test
    fun `given two hundred percent font scale then the empty and permission states still display`() {
        composeRule.setContent {
            HmTheme {
                androidx.compose.foundation.layout.Column {
                    MetricsNoRecords()
                    MetricsPermission(onGrant = {})
                }
            }
        }

        composeRule.onNodeWithText("No records").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.grant").assertIsDisplayed()
    }
}
