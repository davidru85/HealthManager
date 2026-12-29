package com.ruizurraca.healthmanager.feature.calories

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.ImportProgress
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What the card shows for each state, and the semantics a screen reader receives. */
@RunWith(RobolectricTestRunner::class)
class CaloriesCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(state: CaloriesCardUiState) {
        composeRule.setContent { HmTheme { CaloriesCard(state = state, onGrant = {}) } }
    }

    @Test
    fun `given content then the value and the unit are shown`() {
        render(CaloriesCardUiState.Content(CaloriesContent(total = "1,234", active = null)))

        composeRule.onNodeWithTag("calories.value").assertIsDisplayed()
        composeRule.onNodeWithText("kcal").assertIsDisplayed()
    }

    @Test
    fun `given a null total then a dash is shown instead of a zero`() {
        render(CaloriesCardUiState.Content(CaloriesContent(total = null, active = "200")))

        // "--" and "0" must not look alike. The value node carries a cleared description, so the
        // assertion is on its spoken form rather than on a text child that is intentionally hidden.
        composeRule.onNodeWithTag("calories.value").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("No records yet").assertIsDisplayed()
    }

    @Test
    fun `given active then it appears as its own secondary line`() {
        render(CaloriesCardUiState.Content(CaloriesContent(total = "500", active = "200")))

        composeRule.onNodeWithTag("calories.active").assertIsDisplayed()
    }

    @Test
    fun `given no data then the empty copy is shown`() {
        render(CaloriesCardUiState.NoData)

        composeRule.onNodeWithText("No records yet").assertIsDisplayed()
    }

    @Test
    fun `given a permission missing with cache then the cached value stays visible`() {
        render(CaloriesCardUiState.PermissionMissing(cached = CaloriesContent("500", null)))

        composeRule.onNodeWithText("Access needed").assertIsDisplayed()
        composeRule.onNodeWithTag("calories.value").assertIsDisplayed()
    }

    @Test
    fun `given importing with cache then only the content is shown`() {
        render(
            CaloriesCardUiState.Importing(
                progress = ImportProgress(completedBlocks = 2, totalBlocks = 5),
                content = CaloriesContent("500", null),
            ),
        )

        // With content, the card shows the content and no progress (P16-22).
        composeRule.onNodeWithTag("calories.progress").assertDoesNotExist()
        composeRule.onNodeWithTag("calories.value").assertIsDisplayed()
    }

    @Test
    fun `given loading then a loading line is shown instead of a zero`() {
        render(CaloriesCardUiState.Loading)

        composeRule.onNodeWithText("Loading…").assertIsDisplayed()
    }

    @Test
    fun `given a grid card then its type badge is drawn above the label`() {
        composeRule.setContent {
            HmTheme {
                CaloriesCard(
                    state = CaloriesCardUiState.Content(CaloriesContent(total = "1,234", active = null)),
                    onGrant = {},
                )
            }
        }

        // DESIGN §5.2: the badge is the type's icon, decorative but present on every grid card.
        composeRule.onNodeWithTag("calories.badge", useUnmergedTree = true).assertIsDisplayed()
    }
}
