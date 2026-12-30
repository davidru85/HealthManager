package com.ruizurraca.healthmanager.feature.dashboard

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.domain.Freshness
import com.ruizurraca.healthmanager.core.domain.usecase.DegradedMode
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.SyncStatus
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import java.time.Instant
import kotlin.test.assertTrue

/**
 * The state matrix the dashboard owns: syncing, fresh, stale, never synced, and every error, each
 * proven to leave the hero and the cards on screen. "The error replaces the content" is the failure
 * this file exists to catch.
 *
 * It never imports the steps card and never asserts a card value: the card's own states belong to
 * :feature:steps.
 */
@RunWith(RobolectricTestRunner::class)
class DashboardStatesTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(state: DashboardUiState) {
        composeRule.setContent {
            HmTheme {
                DashboardScreen(
                    state = state,
                    onRefresh = {},
                    onOpenSettings = {},
                    onBannerAction = {},
                    hero = { Text("hero-slot") },
                    cards = listOf({ Text("card-slot-0") }, { Text("card-slot-1") }),
                )
            }
        }
    }

    private fun stateWith(
        status: SyncStatus,
        freshness: Freshness,
        degraded: DegradedMode = DegradedMode.NONE,
    ) = DashboardUiState(
        freshness = freshness,
        isRefreshing = status is SyncStatus.Running,
        banners = DashboardBannerMapper.map(status, freshness),
        degradedMode = degraded,
    )

    @Test
    fun `given never synced then the line says so and content is shown`() {
        render(stateWith(SyncStatus.Idle(null), Freshness.Never))

        composeRule.onNodeWithText("Not synced yet").assertIsDisplayed()
        composeRule.onNodeWithText("hero-slot").assertIsDisplayed()
        composeRule.onNodeWithText("card-slot-0").assertIsDisplayed()
    }

    @Test
    fun `given fresh then the age is shown and no banner appears`() {
        render(stateWith(SyncStatus.Idle(Instant.EPOCH), Freshness.Fresh(Duration.ofMinutes(5))))

        composeRule.onNodeWithText("Updated 5 min ago").assertIsDisplayed()
        assertTrue(stateWith(SyncStatus.Idle(Instant.EPOCH), Freshness.Fresh(Duration.ofMinutes(5))).banners.isEmpty())
    }

    @Test
    fun `given stale then the warning line and banner appear with content`() {
        val state = stateWith(SyncStatus.Idle(Instant.EPOCH), Freshness.Stale(Duration.ofDays(2)))
        render(state)

        composeRule.onNodeWithText("Updated 2 d ago").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard.banner.stale").assertIsDisplayed()
        composeRule.onNodeWithText("hero-slot").assertIsDisplayed()
    }

    @Test
    fun `given syncing then the indicator and content are both shown`() {
        render(stateWith(SyncStatus.Running(null, emptySet()), Freshness.Fresh(Duration.ofMinutes(1))))

        composeRule.onNodeWithText("Updating… (Updated 1 min ago)").assertIsDisplayed()
        composeRule.onNodeWithText("hero-slot").assertIsDisplayed()
        composeRule.onNodeWithText("card-slot-1").assertIsDisplayed()
    }

    @Test
    fun `given a recent cache with a running sync then no updating copy or rotation hint is shown`() {
        // P17-01: the ViewModel suppresses the running presentation; the screen renders no
        // "Updating…" copy and keeps the age line and the content intact.
        render(
            DashboardUiState(
                freshness = Freshness.Fresh(Duration.ofMinutes(1)),
                isRefreshing = false,
                banners = emptyList(),
                degradedMode = DegradedMode.NONE,
            ),
        )

        composeRule.onNodeWithText("Updating…", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Updated 1 min ago").assertIsDisplayed()
        composeRule.onNodeWithText("hero-slot").assertIsDisplayed()
    }

    @Test
    fun `given a permission failure then the banner appears and content is never replaced`() =
        oneFailure(SyncFailure.PermissionMissing)

    @Test
    fun `given an unavailable failure then the banner appears and content is never replaced`() =
        oneFailure(SyncFailure.Unavailable)

    @Test
    fun `given a quota failure then the banner appears and content is never replaced`() =
        oneFailure(SyncFailure.QuotaExceeded)

    @Test
    fun `given a transient failure then the banner appears and content is never replaced`() =
        oneFailure(SyncFailure.Transient)

    @Test
    fun `given a storage failure then the banner appears and content is never replaced`() =
        oneFailure(SyncFailure.StorageError)

    @Test
    fun `given an unexpected failure then the banner appears and content is never replaced`() =
        oneFailure(SyncFailure.Unexpected("Boom"))

    /** Each failure in its own composition: `setContent` can only run once per test. */
    private fun oneFailure(failure: SyncFailure) {
        render(stateWith(SyncStatus.Failed(Instant.EPOCH, failure), Freshness.Fresh(Duration.ofMinutes(2))))

        composeRule.onNodeWithTag("dashboard.banner.error").assertIsDisplayed()
        // The failure must not take the data away: cache stays visible while the error is reported.
        composeRule.onNodeWithText("hero-slot").assertIsDisplayed()
        composeRule.onNodeWithText("card-slot-0").assertIsDisplayed()
    }

    @Test
    fun `given a failure and stale data then both banners fit within the cap`() {
        val state =
            stateWith(SyncStatus.Failed(Instant.EPOCH, SyncFailure.Transient), Freshness.Stale(Duration.ofDays(3)))
        render(state)

        assertTrue(state.banners.size <= 2)
        composeRule.onNodeWithTag("dashboard.banner.error").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard.banner.stale").assertIsDisplayed()
    }

    @Test
    fun `given degraded mode then the notice appears and content stays`() {
        val state =
            stateWith(
                SyncStatus.Idle(Instant.EPOCH),
                Freshness.Fresh(Duration.ofMinutes(1)),
                DegradedMode.BACKGROUND_PERMISSION_MISSING,
            )
        render(state)

        // P16-27: the degraded notice is a fixed line by the freshness line, not a banner.
        composeRule.onNodeWithTag("dashboard.degraded").assertIsDisplayed()
        composeRule.onNodeWithText("hero-slot").assertIsDisplayed()
    }

    @Test
    fun `given the error banner then a retry action is offered`() {
        render(
            stateWith(SyncStatus.Failed(Instant.EPOCH, SyncFailure.Transient), Freshness.Fresh(Duration.ofMinutes(1))),
        )

        composeRule.onNodeWithText("Retry").assertIsDisplayed()
    }

    @Test
    fun `given a permission failure then no retry action is offered`() {
        render(
            stateWith(
                SyncStatus.Failed(Instant.EPOCH, SyncFailure.PermissionMissing),
                Freshness.Fresh(Duration.ofMinutes(1)),
            ),
        )

        composeRule.onNodeWithText("Retry").assertDoesNotExist()
    }
}
