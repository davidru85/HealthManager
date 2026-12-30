package com.ruizurraca.healthmanager.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.MotionScheme
import com.ruizurraca.healthmanager.core.designsystem.HmMotion

/** DESIGN §14.8: the three patterns the app uses, chosen per route pair. */
internal enum class NavPattern { CONTAINER, SHARED_AXIS, FADE_THROUGH }

/**
 * The pairs `DESIGN` §14.8 names as container transforms, as **unordered** sets so the table holds in
 * both directions and a back gesture animates like the forward one.
 */
private val containerPairs: Set<Set<String>> =
    setOf(
        setOf(Routes.DASHBOARD, Routes.STEPS),
        setOf(Routes.DASHBOARD, Routes.HEART_RATE),
        setOf(Routes.DASHBOARD, Routes.SLEEP),
        setOf(Routes.DASHBOARD, Routes.WEIGHT),
        setOf(Routes.DASHBOARD, Routes.CALORIES),
        setOf(Routes.DASHBOARD, Routes.EXERCISE),
        setOf(Routes.STEPS, Routes.STEPS_DAY),
        setOf(Routes.SLEEP, Routes.SLEEP_DETAIL),
        setOf(Routes.WEIGHT, Routes.WEIGHT_DETAIL),
        setOf(Routes.EXERCISE, Routes.EXERCISE_DETAIL),
        setOf(Routes.HEART_RATE, Routes.HEART_RATE_DAY),
    )

/**
 * DESIGN §14.8: onboarding fades through, a card or a row to its screen is a container transform, and
 * every other pair (today: dashboard ↔ settings) is the horizontal shared axis.
 */
internal fun navPattern(
    from: String?,
    to: String?,
): NavPattern =
    when {
        from == Routes.ONBOARDING || to == Routes.ONBOARDING -> NavPattern.FADE_THROUGH
        setOf(from, to) in containerPairs -> NavPattern.CONTAINER
        else -> NavPattern.SHARED_AXIS
    }

/**
 * The transitions `HmApp` hands to its `NavHost`. The spatial springs come from the theme's
 * `MotionScheme` (DESIGN §14.5); the two fades come from [HmMotion] because a spring cannot wait.
 *
 * [offsetPx] is already signed for the layout direction: +30 dp on the axis in left-to-right, −30 dp in
 * right-to-left, so the shared axis points the way the text does.
 */
internal class HmNavTransitions(
    private val motion: MotionScheme,
    private val offsetPx: Int,
) {
    fun enter(pattern: NavPattern): EnterTransition =
        when (pattern) {
            NavPattern.SHARED_AXIS -> slideIn(offsetPx)
            NavPattern.FADE_THROUGH -> fadeThroughIn()
            NavPattern.CONTAINER -> fadeIn(motion.defaultEffectsSpec())
        }

    fun exit(pattern: NavPattern): ExitTransition =
        when (pattern) {
            NavPattern.SHARED_AXIS -> slideOut(-offsetPx)
            NavPattern.FADE_THROUGH -> fadeOut(HmMotion.fadeOutFirst())
            NavPattern.CONTAINER -> fadeOut(motion.defaultEffectsSpec())
        }

    fun popEnter(pattern: NavPattern): EnterTransition =
        if (pattern == NavPattern.SHARED_AXIS) slideIn(-offsetPx) else enter(pattern)

    fun popExit(pattern: NavPattern): ExitTransition =
        if (pattern == NavPattern.SHARED_AXIS) slideOut(offsetPx) else exit(pattern)

    private fun slideIn(from: Int): EnterTransition =
        slideInHorizontally(motion.defaultSpatialSpec()) { from } + fadeIn(HmMotion.fadeInAfter())

    private fun slideOut(to: Int): ExitTransition =
        slideOutHorizontally(motion.defaultSpatialSpec()) { to } + fadeOut(HmMotion.fadeOutFirst())

    private fun fadeThroughIn(): EnterTransition =
        fadeIn(HmMotion.fadeInAfter()) +
            scaleIn(
                animationSpec = HmMotion.fadeInAfter(),
                initialScale = HmMotion.FADE_THROUGH_INITIAL_SCALE,
            )
}
