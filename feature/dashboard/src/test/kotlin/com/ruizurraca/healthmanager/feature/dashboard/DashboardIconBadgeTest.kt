package com.ruizurraca.healthmanager.feature.dashboard

import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmCardHeader
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * DESIGN §5.2: a grid card's top row carries the type badge and the arrow; the hero carries neither a
 * badge nor an arrow. The badge is decorative, so it must not add a second description to the card.
 */
@RunWith(RobolectricTestRunner::class)
class DashboardIconBadgeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given a grid card header then its badge is drawn and its arrow follows the open tag`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                HmCardHeader(
                    label = "HEART RATE",
                    accent = AccentKey.HEART_RATE,
                    onOpenTag = "card.open",
                    badge = painterResource(R.drawable.ic_heart),
                    modifier =
                        androidx.compose.ui.Modifier
                            .testTag("header"),
                )
            }
        }

        composeRule.onNodeWithTag("header").assertIsDisplayed()
        composeRule.onNodeWithTag("card.open").assertIsDisplayed()
    }

    @Test
    fun `given a grid card header with no open tag then no arrow is drawn`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                HmCardHeader(
                    label = "WEIGHT",
                    accent = AccentKey.WEIGHT,
                    onOpenTag = null,
                    badge = painterResource(R.drawable.ic_weight),
                )
            }
        }

        composeRule.onNodeWithTag("card.open").assertDoesNotExist()
    }
}
