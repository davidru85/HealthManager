package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

/**
 * The Settings policy row must open the **exact** published URL — no rewrite, no fallback. A row that
 * opens a different document is worse than a missing row, because the store listing says the policy
 * is available.
 */
@RunWith(RobolectricTestRunner::class)
class PrivacySectionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val published = "https://davidru85.github.io/privacy/healthmanager/"

    @Test
    fun `given a policy url then clicking the row emits exactly it once`() {
        val opened = mutableListOf<String>()
        composeRule.setContent {
            HmTheme {
                SettingsScreen(
                    state = SettingsUiState(),
                    onSyncNow = {},
                    onDismissError = {},
                    privacyUrl = published,
                    onOpenPrivacy = { opened += it },
                )
            }
        }

        // The row sits below the fold in a long settings list.
        composeRule.onNodeWithTag("settings.list").performScrollToNode(hasTestTag("settings.privacy.open"))
        composeRule.onNodeWithTag("settings.privacy.open").performClick()

        assertEquals(listOf(published), opened)
    }

    @Test
    fun `given no policy url then the row is absent, not disabled`() {
        composeRule.setContent {
            HmTheme {
                SettingsScreen(
                    state = SettingsUiState(),
                    onSyncNow = {},
                    onDismissError = {},
                    privacyUrl = null,
                )
            }
        }

        // A disabled-looking link implies the policy exists and is broken; absence is honest.
        composeRule.onNodeWithTag("settings.privacy.open").assertDoesNotExist()
    }
}
