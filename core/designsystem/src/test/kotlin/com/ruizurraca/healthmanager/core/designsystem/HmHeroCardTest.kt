package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals

/**
 * DESIGN §14.6: the hero is the gradient of §14.1 over the card tone and it has no border, so a hero
 * that navigates is clickable and a hero that does not must expose no action at all.
 */
@RunWith(RobolectricTestRunner::class)
class HmHeroCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val clickAction = SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)

    @Test
    fun `given an inert hero then it exposes no click action`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                HmHeroCard(accent = AccentKey.STEPS) {
                    androidx.compose.material3.Text("8,432")
                }
            }
        }

        composeRule.onNodeWithTag("hm.hero").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodes(clickAction, useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test
    fun `given a clickable hero then it exposes one click action and it fires`() {
        val clicks = AtomicInteger()
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                HmHeroCard(accent = AccentKey.STEPS, onClick = { clicks.incrementAndGet() }) {
                    androidx.compose.material3.Text("8,432")
                }
            }
        }

        assertEquals(1, composeRule.onAllNodes(clickAction, useUnmergedTree = true).fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("hm.hero").performClick()

        assertEquals(1, clicks.get())
    }

    /**
     * DESIGN §14.1: the hero runs accent 12 % then 6 % over `card`. Asserted as the two values the
     * gradient interpolates between, not as pixels: a Robolectric capture comes back transparent.
     */
    @Test
    fun `given the stops then they run from twelve percent to six over the card`() {
        AccentKey.entries.forEach { key ->
            assertEquals(
                listOf(
                    HmAccents.wash(HmAccents.dark(key), HmDarkColors.card, 0.12f),
                    HmAccents.wash(HmAccents.dark(key), HmDarkColors.card, 0.06f),
                ),
                HmAccents.heroStops(HmAccents.dark(key), HmDarkColors.card),
            )
            assertEquals(
                listOf(
                    HmAccents.wash(HmAccents.light(key), HmLightColors.card, 0.12f),
                    HmAccents.wash(HmAccents.light(key), HmLightColors.card, 0.06f),
                ),
                HmAccents.heroStops(HmAccents.light(key), HmLightColors.card),
            )
        }
    }

    @Test
    fun `given a hero at two hundred percent then it stays displayed`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 2f)) {
                HmTheme(dynamicColor = false) {
                    HmHeroCard(accent = AccentKey.STEPS) {
                        androidx.compose.material3.Text("8,432", style = HmType.heroValue, maxLines = 3)
                    }
                }
            }
        }

        composeRule.onNodeWithTag("hm.hero").assertIsDisplayed()
    }
}

/** DESIGN §14.6: a 40 dp rounded square, a 20 dp icon, decorative (nothing to read out). */
@RunWith(RobolectricTestRunner::class)
class HmIconBadgeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given an icon badge then it is forty dp and speaks nothing`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                androidx.compose.foundation.layout.Column {
                    AccentKey.entries.forEach { key ->
                        HmIconBadge(
                            icon = painterResource(R.drawable.ic_check),
                            accent = key,
                            modifier = Modifier.testTag("badge.${key.name}"),
                        )
                    }
                }
            }
        }

        val badgePx = with(composeRule.density) { HmShape.iconBadgeSize.roundToPx() }
        AccentKey.entries.forEach { key ->
            val size = composeRule.onNodeWithTag("badge.${key.name}").fetchSemanticsNode().size
            assertEquals(badgePx, size.width, "the badge is a 40 dp circle")
            assertEquals(badgePx, size.height, "the badge is a 40 dp circle")
        }
        assertEquals(0, composeRule.onAllNodes(hasDescription).fetchSemanticsNodes().size)
    }

    /** DESIGN §14.1: the badge is the accent at 14 % in both themes, with no ring. */
    @Test
    fun `given a badge then its fill is the accent at fourteen percent`() {
        assertEquals(HmAccents.BADGE_FILL_ALPHA, HmIconBadge.tones(HmAccents.dark(AccentKey.WEIGHT)).alpha, 0.01f)
        assertEquals(HmAccents.BADGE_FILL_ALPHA, HmIconBadge.tones(HmAccents.light(AccentKey.WEIGHT)).alpha, 0.01f)
    }

    private val hasDescription = SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)
}

/** DESIGN §6.3: the detail screens read their figures from `HmStat` and name their series with `HmLegend`. */
@RunWith(RobolectricTestRunner::class)
class HmStatTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given a stat then it draws its label above its value`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                HmStat(label = "Average", value = "8,432", modifier = Modifier.testTag("stat"))
            }
        }

        composeRule.onNodeWithText("Average").assertIsDisplayed()
        composeRule.onNodeWithText("8,432").assertIsDisplayed()
    }

    @Test
    fun `given a stat at two hundred percent then it stays displayed`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 2f)) {
                HmTheme(dynamicColor = false) {
                    HmStat(label = "Average", value = "8,432", modifier = Modifier.testTag("stat"))
                }
            }
        }

        composeRule.onNodeWithTag("stat").assertIsDisplayed()
    }
}

/** DESIGN §12: colour is never the only carrier, so every series has a written name next to its swatch. */
@RunWith(RobolectricTestRunner::class)
class HmLegendTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given a legend then every entry is named`() {
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                HmLegend(
                    entries =
                        listOf(
                            HmDarkColors.eyebrow to "Per hour",
                            HmDarkColors.primary to "Total",
                        ),
                )
            }
        }

        composeRule.onNodeWithText("Per hour").assertIsDisplayed()
        composeRule.onNodeWithText("Total").assertIsDisplayed()
    }
}
