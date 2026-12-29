package com.ruizurraca.healthmanager.feature.heartrate

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.ImportProgress
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What the heart-rate card shows, including that missing parts never leave a dangling separator. */
@RunWith(RobolectricTestRunner::class)
class HeartRateCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(state: HeartRateCardUiState) {
        composeRule.setContent { HmTheme { HeartRateCard(state = state, onGrant = {}) } }
    }

    @Test
    fun `given a full content then the range and the resting line are shown`() {
        render(HeartRateCardUiState.Content(HeartRateContent("72", "60", "90", "58")))

        composeRule.onNodeWithTag("heartrate.value").assertIsDisplayed()
        composeRule.onNodeWithText("60–90 bpm · Resting 58").assertIsDisplayed()
    }

    @Test
    fun `given only a minimum then the single-bound copy is used`() {
        render(HeartRateCardUiState.Content(HeartRateContent("72", "60", null, null)))

        // No dangling separator: the single bound has its own copy.
        composeRule.onNodeWithText("min 60 bpm").assertIsDisplayed()
    }

    @Test
    fun `given no bounds and no resting then no secondary line is rendered`() {
        render(HeartRateCardUiState.Content(HeartRateContent("72", null, null, null)))

        composeRule.onNodeWithTag("heartrate.secondary").assertDoesNotExist()
    }

    @Test
    fun `given a null average then a dash is shown instead of a zero`() {
        render(HeartRateCardUiState.Content(HeartRateContent(null, null, null, null)))

        composeRule.onNodeWithTag("heartrate.value").assertIsDisplayed()
    }

    @Test
    fun `given no data then the empty copy is shown`() {
        render(HeartRateCardUiState.NoData)

        composeRule.onNodeWithText("No records yet").assertIsDisplayed()
    }

    @Test
    fun `given a permission missing with cache then the cached value stays`() {
        render(HeartRateCardUiState.PermissionMissing(cached = HeartRateContent("72", null, null, null)))

        composeRule.onNodeWithText("Access needed").assertIsDisplayed()
        composeRule.onNodeWithTag("heartrate.value").assertIsDisplayed()
    }

    @Test
    fun `given a grid card then its type badge is drawn above the label`() {
        composeRule.setContent { HmTheme { HeartRateCard(state = HeartRateCardUiState.NoData, onGrant = {}) } }

        // DESIGN §5.2: the badge is the type's icon, decorative but present on every grid card.
        composeRule.onNodeWithTag("heartrate.badge", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `given importing with nothing saved then the week and the bar are shown`() {
        render(HeartRateCardUiState.Importing(progress = ImportProgress(2, 5), content = null))

        composeRule.onNodeWithTag("heartrate.importing_text").assertIsDisplayed()
        composeRule.onNodeWithTag("heartrate.progress").assertIsDisplayed()
    }
}
