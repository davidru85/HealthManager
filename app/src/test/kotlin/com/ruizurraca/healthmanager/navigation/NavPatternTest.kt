package com.ruizurraca.healthmanager.navigation

import org.junit.Test
import kotlin.test.assertEquals

/**
 * DESIGN §14.8: three patterns, chosen from the **unordered** pair of route templates. The table is
 * asserted in both directions, because a `navPattern(to, from)` that only works forwards is exactly
 * the bug a one-direction test misses.
 */
class NavPatternTest {
    @Test
    fun `given onboarding on either side then the pattern is fade through`() {
        assertEquals(NavPattern.FADE_THROUGH, navPattern(Routes.ONBOARDING, Routes.DASHBOARD))
        assertEquals(NavPattern.FADE_THROUGH, navPattern(Routes.DASHBOARD, Routes.ONBOARDING))
        assertEquals(NavPattern.FADE_THROUGH, navPattern(Routes.ONBOARDING, Routes.STEPS))
        assertEquals(NavPattern.FADE_THROUGH, navPattern(Routes.STEPS, Routes.ONBOARDING))
    }

    @Test
    fun `given the dashboard and a list then the pattern is a container transform`() {
        val lists =
            listOf(
                Routes.STEPS,
                Routes.HEART_RATE,
                Routes.SLEEP,
                Routes.WEIGHT,
                Routes.CALORIES,
                Routes.EXERCISE,
            )
        lists.forEach { list ->
            assertEquals(NavPattern.CONTAINER, navPattern(Routes.DASHBOARD, list), "dashboard → $list")
            assertEquals(NavPattern.CONTAINER, navPattern(list, Routes.DASHBOARD), "$list → dashboard")
        }
    }

    @Test
    fun `given a list and its detail then the pattern is a container transform`() {
        val pairs =
            listOf(
                Routes.STEPS to Routes.STEPS_DAY,
                Routes.SLEEP to Routes.SLEEP_DETAIL,
                Routes.WEIGHT to Routes.WEIGHT_DETAIL,
                Routes.EXERCISE to Routes.EXERCISE_DETAIL,
                Routes.HEART_RATE to Routes.HEART_RATE_DAY,
            )
        pairs.forEach { (list, detail) ->
            assertEquals(NavPattern.CONTAINER, navPattern(list, detail), "$list → $detail")
            assertEquals(NavPattern.CONTAINER, navPattern(detail, list), "$detail → $list")
        }
    }

    @Test
    fun `given any other pair then the pattern is the shared axis`() {
        assertEquals(NavPattern.SHARED_AXIS, navPattern(Routes.DASHBOARD, Routes.SETTINGS))
        assertEquals(NavPattern.SHARED_AXIS, navPattern(Routes.SETTINGS, Routes.DASHBOARD))
        // A list that is neither a card's target nor a row's source still slides.
        assertEquals(NavPattern.SHARED_AXIS, navPattern(Routes.STEPS, Routes.SLEEP))
    }

    @Test
    fun `given no previous screen then the start destination slides in`() {
        assertEquals(NavPattern.SHARED_AXIS, navPattern(null, Routes.DASHBOARD))
    }

    @Test
    fun `given an onboarding pair then it never becomes a container transform`() {
        // Onboarding is the one route that must not try to share bounds with anything: there is no card
        // on its screens to share them with.
        assertEquals(NavPattern.FADE_THROUGH, navPattern(Routes.ONBOARDING, Routes.ONBOARDING))
    }
}
