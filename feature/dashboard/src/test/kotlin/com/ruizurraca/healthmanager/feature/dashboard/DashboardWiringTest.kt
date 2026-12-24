package com.ruizurraca.healthmanager.feature.dashboard

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DashboardWiringTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given the dashboard module when rendering a text then compose draws it`() {
        composeRule.setContent { MaterialTheme { Text("hm") } }

        composeRule.onNodeWithText("hm").assertIsDisplayed()
    }
}
