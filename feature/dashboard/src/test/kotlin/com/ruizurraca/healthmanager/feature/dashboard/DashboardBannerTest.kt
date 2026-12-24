package com.ruizurraca.healthmanager.feature.dashboard

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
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
import kotlin.test.assertEquals

/**
 * DESIGN §5.3: a banner is a card with a leading icon, and each kind has its own so a reader who
 * cannot tell the tints apart still knows which one fired. Stale data is a warning, not an error: it
 * used to be drawn in the error colour, which says "something broke" about data that is merely old.
 */
@RunWith(RobolectricTestRunner::class)
class DashboardBannerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(banners: List<DashboardBanner>) {
        composeRule.setContent {
            HmTheme(darkTheme = false, dynamicColor = false) {
                DashboardScreen(
                    state = DashboardUiState(freshness = Freshness.Fresh(Duration.ofMinutes(5)), banners = banners),
                    onRefresh = {},
                    onOpenSettings = {},
                    onBannerAction = {},
                    hero = { Text("hero") },
                    cards = emptyList(),
                )
            }
        }
    }

    @Test
    fun `given the three banner kinds then each draws its own icon`() {
        render(
            listOf(
                DashboardBanner(DashboardBannerKind.ERROR, DashboardBannerMessage.TRANSIENT, BannerAction.RETRY),
                DashboardBanner(DashboardBannerKind.STALE, DashboardBannerMessage.STALE, BannerAction.RETRY),
                DashboardBanner(DashboardBannerKind.DEGRADED, DashboardBannerMessage.DEGRADED, null),
            ),
        )

        // A banner is never text alone: the icon is the non-colour carrier of its kind.
        listOf("error", "stale", "degraded").forEach { kind ->
            composeRule.onNodeWithTag("dashboard.banner.$kind").assertIsDisplayed()
            composeRule
                .onNodeWithTag("dashboard.banner.$kind.icon", useUnmergedTree = true)
                .assertExists()
        }
    }

    @Test
    fun `given each banner kind then its tone follows the design`() {
        // The tone is a pure decision, pinned here: stale reads warning, never error.
        assertEquals(BannerTone.ERROR, DashboardBannerTone.of(DashboardBannerKind.ERROR))
        assertEquals(BannerTone.WARNING, DashboardBannerTone.of(DashboardBannerKind.STALE))
        assertEquals(BannerTone.INFO, DashboardBannerTone.of(DashboardBannerKind.DEGRADED))
    }

    @Test
    fun `given a failure then its banner is the error kind and no stale banner appears`() {
        val banners =
            DashboardBannerMapper.map(
                SyncStatus.Failed(Instant.EPOCH, SyncFailure.Transient),
                DegradedMode.NONE,
                Freshness.Fresh(Duration.ofMinutes(2)),
            )
        render(banners)

        composeRule.onNodeWithTag("dashboard.banner.error").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard.banner.stale").assertDoesNotExist()
    }

    @Test
    fun `given a banner with no action then it exposes none`() {
        render(listOf(DashboardBanner(DashboardBannerKind.DEGRADED, DashboardBannerMessage.DEGRADED, null)))

        composeRule.onNodeWithTag("dashboard.banner_action").assertDoesNotExist()
    }
}
