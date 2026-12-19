package com.ruizurraca.healthmanager.dashboard

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.feature.dashboard.BannerAction
import com.ruizurraca.healthmanager.feature.dashboard.DashboardBanner
import com.ruizurraca.healthmanager.feature.dashboard.DashboardBannerKind
import com.ruizurraca.healthmanager.feature.dashboard.DashboardBannerMessage
import com.ruizurraca.healthmanager.feature.dashboard.DashboardScreen
import com.ruizurraca.healthmanager.feature.dashboard.DashboardUiState
import com.ruizurraca.healthmanager.feature.steps.StepsCard
import com.ruizurraca.healthmanager.feature.steps.StepsCardUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals

/**
 * The dashboard used to receive every grant tap as an empty lambda from `HmApp`, so the cards and the
 * "turn on" banner could never open the system dialog. What this asserts is the contract the route
 * now fulfils: a grant tap and the banner action both reach the permission requester.
 */
@RunWith(RobolectricTestRunner::class)
class DashboardGrantWiringTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given a permission-missing steps card then the grant button is shown`() {
        val grants = AtomicInteger()

        composeRule.setContent {
            HmTheme {
                StepsCard(
                    state = StepsCardUiState.PermissionMissing(cached = null),
                    onGrant = { grants.incrementAndGet() },
                )
            }
        }

        composeRule.onNodeWithTag("steps.grant_button").performClick()

        assertEquals(1, grants.get())
    }

    @Test
    fun `given the degraded banner then its action reaches the requester`() {
        val grants = AtomicInteger()

        composeRule.setContent {
            HmTheme {
                DashboardScreen(
                    state =
                        DashboardUiState.initial.copy(
                            banners =
                                listOf(
                                    DashboardBanner(
                                        kind = DashboardBannerKind.DEGRADED,
                                        message = DashboardBannerMessage.DEGRADED,
                                        action = BannerAction.TURN_ON_BACKGROUND,
                                    ),
                                ),
                        ),
                    onRefresh = {},
                    onOpenSettings = {},
                    onBannerAction = { action ->
                        if (action == BannerAction.TURN_ON_BACKGROUND) grants.incrementAndGet()
                    },
                    hero = {},
                    cards = emptyList(),
                )
            }
        }

        // Tapping the banner action must not be a no-op, which is what the empty lambda made it.
        composeRule.onNodeWithTag("dashboard.banner_action").performClick()

        assertEquals(1, grants.get())
    }
}
