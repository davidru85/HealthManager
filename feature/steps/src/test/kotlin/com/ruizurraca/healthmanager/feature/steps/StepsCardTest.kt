package com.ruizurraca.healthmanager.feature.steps

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.ImportProgress
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals

/** What the card shows and what it lets the user do, per state. */
@RunWith(RobolectricTestRunner::class)
class StepsCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val week =
        listOf(
            StepsWeekDay("Wed", "3,100", false, count = 3_100),
            StepsWeekDay("Thu", null, false),
            StepsWeekDay("Fri", "9,800", false, count = 9_800),
            StepsWeekDay("Sat", "0", false, count = 0),
            StepsWeekDay("Sun", "4,020", false, count = 4_020),
            StepsWeekDay("Mon", "7,400", false, count = 7_400),
            StepsWeekDay("Tue", "12,345", true, count = 12_345),
        )

    private val content =
        StepsContent(value = "12,345", week = week)

    private fun render(
        state: StepsCardUiState,
        onGrant: () -> Unit = {},
    ) {
        composeRule.setContent { HmTheme { StepsCard(state = state, onGrant = onGrant) } }
    }

    @Test
    fun `given content then the value and the week chart are shown`() {
        render(StepsCardUiState.Content(content))

        composeRule.onNodeWithTag("steps.value").assertIsDisplayed()
        composeRule.onNodeWithTag("steps.week_chart").assertIsDisplayed()
    }

    @Test
    fun `given content then the accessibility value carries the number`() {
        render(StepsCardUiState.Content(content))

        // A screen reader hears the counted value, not only the bars.
        composeRule.onNodeWithContentDescription("12,345").assertExists()
    }

    @Test
    fun `given no data then the card says so`() {
        render(StepsCardUiState.NoData)

        composeRule.onNodeWithText("No step data yet").assertIsDisplayed()
    }

    @Test
    fun `given loading then the chart is not drawn`() {
        render(StepsCardUiState.Loading)

        composeRule.onNodeWithTag("steps.week_chart").assertDoesNotExist()
    }

    @Test
    fun `given importing with nothing saved then the week and the bar are shown`() {
        render(StepsCardUiState.Importing(ImportProgress(2, 5), null))

        composeRule.onNodeWithTag("steps.importing_text").assertIsDisplayed()
        composeRule.onNodeWithTag("steps.progress").assertIsDisplayed()
    }

    @Test
    fun `given importing then the text says which week of how many`() {
        render(StepsCardUiState.Importing(ImportProgress(2, 5), null))

        // A bar alone says "something is happening"; the numbers say how long it will take, which is
        // the only thing that makes a multi-minute first import bearable.
        composeRule.onNodeWithText("Importing week 2 of 5").assertIsDisplayed()
    }

    @Test
    fun `given the last block then the text says the last week, not week 6 of 5`() {
        render(StepsCardUiState.Importing(ImportProgress(5, 5), null))

        composeRule.onNodeWithText("Importing week 5 of 5").assertIsDisplayed()
    }

    @Test
    fun `given importing with cache then the cached value stays visible`() {
        render(StepsCardUiState.Importing(ImportProgress(2, 5), content))

        // The value node clears its text semantics on purpose (it exposes a content description
        // instead), so the cached state is asserted through the tag.
        composeRule.onNodeWithTag("steps.value").assertIsDisplayed()
    }

    @Test
    fun `given permission missing then the grant button requests access`() {
        val calls = AtomicInteger()
        render(StepsCardUiState.PermissionMissing(null), onGrant = { calls.incrementAndGet() })

        composeRule.onNodeWithTag("steps.grant_button").performClick()

        assertEquals(1, calls.get())
    }

    @Test
    fun `given permission missing with cache then the cached value stays visible`() {
        render(StepsCardUiState.PermissionMissing(content))

        // The lock state must not hide what was already read.
        // The value node clears its text semantics on purpose (it exposes a content description
        // instead), so the cached state is asserted through the tag.
        composeRule.onNodeWithTag("steps.value").assertIsDisplayed()
    }

    @Test
    fun `given permission missing without cache then no chart is drawn`() {
        render(StepsCardUiState.PermissionMissing(null))

        composeRule.onNodeWithTag("steps.week_chart").assertDoesNotExist()
    }

    @Test
    fun `given a week with data but nothing today then the hero is not the empty sentence`() {
        render(StepsCardUiState.Content(StepsContent(value = null, week = week)))

        composeRule.onNodeWithText("No records today").assertIsDisplayed()
        composeRule.onNodeWithText("No step data yet").assertDoesNotExist()
    }
}
