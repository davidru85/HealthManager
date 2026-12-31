package com.ruizurraca.healthmanager.feature.dashboard

import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.domain.Freshness
import com.ruizurraca.healthmanager.core.domain.usecase.DegradedMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The screen is stateless, so these tests use fake slots and assert only what the dashboard owns:
 * the header, the freshness line, the banners, the slots and the callbacks.
 */
@RunWith(RobolectricTestRunner::class)
class DashboardScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(
        state: DashboardUiState = DashboardUiState(),
        onRefresh: () -> Unit = {},
        onOpenSettings: () -> Unit = {},
        onBannerAction: (BannerAction) -> Unit = {},
        cards: List<@androidx.compose.runtime.Composable () -> Unit> = emptyList(),
    ) {
        composeRule.setContent {
            HmTheme {
                DashboardScreen(
                    state = state,
                    onRefresh = onRefresh,
                    onOpenSettings = onOpenSettings,
                    onBannerAction = onBannerAction,
                    hero = { Text("hero-content") },
                    cards = cards,
                )
            }
        }
    }

    @Test
    fun `given the initial state then the hero slot is shown with the fake content`() {
        render()

        composeRule.onNodeWithTag("dashboard.hero_slot").assertIsDisplayed()
        composeRule.onNodeWithText("hero-content").assertIsDisplayed()
    }

    @Test
    fun `given the initial state then it says not synced instead of showing a spinner`() {
        render(DashboardUiState(freshness = Freshness.Never))

        // An all-screen spinner is forbidden; the first frame is an honest line.
        composeRule.onNodeWithText("Not synced yet").assertIsDisplayed()
    }

    @Test
    fun `given a running sync and no previous age then it says updating`() {
        render(DashboardUiState(isRefreshing = true, freshness = Freshness.Never))

        composeRule.onNodeWithText("Updating…").assertIsDisplayed()
    }

    @Test
    fun `given a running sync with a previous age then both are shown`() {
        render(DashboardUiState(isRefreshing = true, freshness = Freshness.Fresh(Duration.ofMinutes(5))))

        // The user keeps the age while the new one is fetched: content is never replaced by a spinner.
        composeRule.onNodeWithText("Updating… (Updated 5 min ago)").assertIsDisplayed()
    }

    @Test
    fun `given fresh data then the age line is shown`() {
        render(DashboardUiState(freshness = Freshness.Fresh(Duration.ofMinutes(5))))

        composeRule.onNodeWithText("Updated 5 min ago").assertIsDisplayed()
    }

    @Test
    fun `given stale data then the stale line and the banner appear`() {
        render(
            DashboardUiState(
                freshness = Freshness.Stale(Duration.ofDays(2)),
                banners =
                    DashboardBannerMapper.map(
                        com.ruizurraca.healthmanager.core.model.SyncStatus
                            .Idle(null),
                        Freshness.Stale(Duration.ofDays(2)),
                    ),
            ),
        )

        composeRule.onNodeWithTag("dashboard.banner.stale").assertIsDisplayed()
    }

    @Test
    fun `given a banner with an action then the action callback receives it`() {
        val received = AtomicReference<BannerAction>()
        render(
            state =
                DashboardUiState(
                    banners =
                        listOf(
                            DashboardBanner(
                                DashboardBannerKind.ERROR,
                                DashboardBannerMessage.TRANSIENT,
                                BannerAction.RETRY,
                            ),
                        ),
                ),
            onBannerAction = { received.set(it) },
        )

        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(BannerAction.RETRY, received.get())
    }

    @Test
    fun `given the header actions then they are forty eight dp round buttons with their descriptions`() {
        render()

        listOf("dashboard.settings_button", "dashboard.refresh_button").forEach { tag ->
            val bounds = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
            assertTrue(
                bounds.width >= 48.dp && bounds.height >= 48.dp,
                "$tag must be a 48 dp target, was ${bounds.width} x ${bounds.height}",
            )
        }
        // Icon-only buttons carry their description: the visible label is gone.
        composeRule.onNodeWithContentDescription("Settings").assertExists()
        composeRule.onNodeWithContentDescription("Refresh").assertExists()
    }

    @Test
    fun `given a sync running then the refresh turns unless animations are off`() {
        assertTrue(Motion.shouldRotate(animationScale = 1f))
        assertTrue(Motion.shouldRotate(animationScale = 0.5f))
        // The system "remove animations" setting reports zero: the icon must stand still.
        assertEquals(false, Motion.shouldRotate(animationScale = 0f))
    }

    @Test
    fun `given the header then it reads my health today over the title`() {
        render()

        composeRule.onNodeWithText("MY HEALTH TODAY").assertIsDisplayed()
        composeRule.onNodeWithText("Health Manager").assertIsDisplayed()
    }

    @Test
    fun `given the refresh button then the callback fires once`() {
        val calls = AtomicInteger()
        render(onRefresh = { calls.incrementAndGet() })

        composeRule.onNodeWithTag("dashboard.refresh_button").performClick()

        assertEquals(1, calls.get())
    }

    @Test
    fun `given the settings button then the callback fires once`() {
        val calls = AtomicInteger()
        render(onOpenSettings = { calls.incrementAndGet() })

        composeRule.onNodeWithTag("dashboard.settings_button").performClick()

        assertEquals(1, calls.get())
    }

    @Test
    fun `given three fake cards then three slots are tagged in order`() {
        render(cards = listOf({ Text("card-0") }, { Text("card-1") }, { Text("card-2") }))

        composeRule.onNodeWithTag("dashboard.card_slot.0").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard.card_slot.1").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard.card_slot.2").assertIsDisplayed()
    }

    @Test
    fun `given an arbitrary card order then the slots keep that order`() {
        render(cards = listOf({ Text("last-by-name") }, { Text("first-by-name") }))

        // The dashboard does not sort or group: the caller decides, and the slots must not reorder.
        composeRule.onNodeWithTag("dashboard.card_slot.0").assertIsDisplayed()
        composeRule.onNodeWithText("last-by-name").assertIsDisplayed()
    }

    @Test
    fun `given no cards then no card slot exists`() {
        render(cards = emptyList())

        composeRule.onNodeWithTag("dashboard.card_slot.0").assertDoesNotExist()
    }

    @Test
    fun `given font scale two then the settings and refresh labels are not clipped`() {
        composeRule.setContent {
            HmTheme {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalDensity provides
                        androidx.compose.ui.unit
                            .Density(density = 1f, fontScale = 2f),
                ) {
                    DashboardScreen(
                        state = DashboardUiState.initial,
                        onRefresh = {},
                        onOpenSettings = {},
                        onBannerAction = {},
                        hero = {},
                        cards = emptyList(),
                    )
                }
            }
        }

        // Inside a 40 dp IconButton the text truncated to "Setti/ngs"; a TextButton shows it whole.
        composeRule.onNodeWithTag("dashboard.settings_button").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard.refresh_button").assertIsDisplayed()
    }

    @Test
    fun `given font scale two then the title has the full width and the buttons sit below it`() {
        composeRule.setContent {
            HmTheme {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalDensity provides
                        androidx.compose.ui.unit
                            .Density(density = 1f, fontScale = 2f),
                ) {
                    DashboardScreen(
                        state = DashboardUiState.initial,
                        onRefresh = {},
                        onOpenSettings = {},
                        onBannerAction = {},
                        hero = {},
                        cards = emptyList(),
                    )
                }
            }
        }

        val root = composeRule.onRoot().getUnclippedBoundsInRoot()
        val title = composeRule.onNodeWithTag("dashboard.title").getUnclippedBoundsInRoot()
        val settings = composeRule.onNodeWithTag("dashboard.settings_button").getUnclippedBoundsInRoot()
        val refresh = composeRule.onNodeWithTag("dashboard.refresh_button").getUnclippedBoundsInRoot()

        // A title sharing the row with two buttons got the leftover width and broke inside a word
        // ("Healt/h/Mana/ger"). Full width minus the screen margin is what no longer forces that.
        assertEquals(
            (root.width - HmSpacing.screenMargin - HmSpacing.screenMargin).value,
            title.width.value,
            absoluteTolerance = 0.5f,
            message = "the title must own the row, not the leftover width",
        )
        // Row one holds the actions; the title starts below it. The eyebrow shares that row.
        assertTrue(
            settings.bottom <= title.top && refresh.bottom <= title.top,
            "the actions belong above the title, got title.top=${title.top} settings=${settings.bottom}",
        )
    }

    @Test
    fun `given an error stale data and degraded mode then both banners and the line are shown`() {
        render(
            DashboardUiState(
                freshness = Freshness.Stale(java.time.Duration.ofHours(30)),
                banners =
                    listOf(
                        DashboardBanner(
                            DashboardBannerKind.ERROR,
                            DashboardBannerMessage.TRANSIENT,
                            BannerAction.RETRY,
                        ),
                        DashboardBanner(
                            DashboardBannerKind.STALE,
                            DashboardBannerMessage.STALE,
                            BannerAction.RETRY,
                        ),
                    ),
                degradedMode = DegradedMode.BACKGROUND_PERMISSION_MISSING,
            ),
        )

        // P16-27: the fixed line coexists with the two banners, it does not replace or hide them.
        composeRule.onNodeWithTag("dashboard.degraded").assertExists()
        // Two tags, one per kind.
        composeRule.onNodeWithTag("dashboard.banner.error").assertExists()
        composeRule.onNodeWithTag("dashboard.banner.stale").assertExists()
    }

    @Test
    fun `given background unavailable then the line has no button`() {
        render(DashboardUiState(degradedMode = DegradedMode.BACKGROUND_UNAVAILABLE))

        composeRule.onNodeWithTag("dashboard.degraded").assertExists()
        composeRule.onNodeWithTag("dashboard.degraded_action").assertDoesNotExist()
    }

    @Test
    fun `given no degraded mode then there is no line`() {
        render(DashboardUiState(degradedMode = DegradedMode.NONE))

        composeRule.onNodeWithTag("dashboard.degraded").assertDoesNotExist()
    }

    @Test
    fun `given the dashboard then the disabled AI pill is shown`() {
        render()

        composeRule.onNodeWithTag("metrics.ai_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.ai_pill").assert(
            androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(
                androidx.compose.ui.semantics.SemanticsProperties.Disabled,
            ),
        )
    }

    @Test
    fun `given the last card when scrolled to the end then the pill does not cover it`() {
        render(cards = List(6) { index -> { Text("card-$index", modifier = Modifier.height(200.dp)) } })

        composeRule.onNodeWithTag("dashboard.grid").performScrollToNode(hasText("card-5"))
        composeRule.onNodeWithTag("dashboard.grid").performTouchInput { repeat(3) { swipeUp() } }

        val card = composeRule.onNodeWithTag("dashboard.card_slot.5").getUnclippedBoundsInRoot()
        val pill = composeRule.onNodeWithTag("metrics.ai_pill").getUnclippedBoundsInRoot()
        assertTrue(card.bottom <= pill.top, "card bottom ${card.bottom} overlaps pill top ${pill.top}")
    }

    @Test
    fun `given a snackbar then it does not overlap the pill`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            HmTheme {
                DashboardScreen(
                    state = DashboardUiState(),
                    onRefresh = {},
                    onOpenSettings = {},
                    onBannerAction = {},
                    hero = { Text("hero-content") },
                    cards = emptyList(),
                    snackbarMessage = DashboardBannerMessage.entries.first(),
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(SNACKBAR_ENTER_MS)

        val snackbar = composeRule.onNodeWithTag("dashboard.snackbar").getUnclippedBoundsInRoot()
        val pill = composeRule.onNodeWithTag("metrics.ai_pill").getUnclippedBoundsInRoot()
        assertTrue(snackbar.bottom <= pill.top, "snackbar ${snackbar.bottom} overlaps pill ${pill.top}")
    }

    private companion object {
        const val SNACKBAR_ENTER_MS = 1_000L
    }
}
