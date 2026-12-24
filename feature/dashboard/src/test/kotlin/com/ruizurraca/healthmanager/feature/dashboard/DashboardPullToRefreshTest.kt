package com.ruizurraca.healthmanager.feature.dashboard

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.domain.Freshness
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals

/**
 * The gesture and the header button must be the same path: one ViewModel method, so two pulls produce
 * two manual requests and the coordinator's join is what prevents a second run — not a second guard
 * here.
 */
@RunWith(RobolectricTestRunner::class)
class DashboardPullToRefreshTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(
        state: DashboardUiState = DashboardUiState(),
        onRefresh: () -> Unit = {},
    ) {
        composeRule.setContent {
            HmTheme {
                DashboardScreen(
                    state = state,
                    onRefresh = onRefresh,
                    onOpenSettings = {},
                    onBannerAction = {},
                    hero = { Text("hero-content") },
                    cards = listOf({ Text("card-0") }),
                )
            }
        }
    }

    @Test
    fun `given a pull then refresh is requested once`() {
        val calls = AtomicInteger()
        render(onRefresh = { calls.incrementAndGet() })

        composeRule.onNodeWithTag("dashboard.pull_to_refresh").performTouchInput {
            // A pull is a drag down from the top of the list. The header now holds the first row, so
            // the refresh box starts lower than the screen and the gesture starts at its own top.
            down(topCenter)
            moveBy(
                androidx.compose.ui.geometry
                    .Offset(0f, 300f),
                200,
            )
            up()
        }

        assertEquals(1, calls.get())
    }

    @Test
    fun `given two pulls then two requests are made`() {
        val calls = AtomicInteger()
        render(onRefresh = { calls.incrementAndGet() })

        composeRule.onNodeWithTag("dashboard.pull_to_refresh").performTouchInput {
            // A pull is a drag down from the top of the list. The header now holds the first row, so
            // the refresh box starts lower than the screen and the gesture starts at its own top.
            down(topCenter)
            moveBy(
                androidx.compose.ui.geometry
                    .Offset(0f, 300f),
                200,
            )
            up()
        }
        composeRule.onNodeWithTag("dashboard.pull_to_refresh").performTouchInput {
            // A pull is a drag down from the top of the list. The header now holds the first row, so
            // the refresh box starts lower than the screen and the gesture starts at its own top.
            down(topCenter)
            moveBy(
                androidx.compose.ui.geometry
                    .Offset(0f, 300f),
                200,
            )
            up()
        }

        // The dashboard does not throttle: joining is the coordinator's job (P6-01).
        assertEquals(2, calls.get())
    }

    @Test
    fun `given refreshing then the hero and cards stay visible`() {
        render(state = DashboardUiState(isRefreshing = true, freshness = Freshness.Fresh(Duration.ofMinutes(1))))

        // The indicator is additive: content is never replaced by a spinner.
        composeRule.onNodeWithText("hero-content").assertIsDisplayed()
        composeRule.onNodeWithText("card-0").assertIsDisplayed()
    }

    @Test
    fun `given a running sync with no new request then the indicator is shown from state`() {
        val calls = AtomicInteger()
        render(state = DashboardUiState(isRefreshing = true), onRefresh = { calls.incrementAndGet() })

        // A sync started elsewhere shows the indicator; it does not create a request by itself.
        composeRule.onNodeWithText("Updating…").assertIsDisplayed()
        assertEquals(0, calls.get())
    }

    @Test
    fun `given not refreshing then no indicator line is shown`() {
        render(state = DashboardUiState(isRefreshing = false, freshness = Freshness.Never))

        composeRule.onNodeWithText("Not synced yet").assertIsDisplayed()
    }
}
