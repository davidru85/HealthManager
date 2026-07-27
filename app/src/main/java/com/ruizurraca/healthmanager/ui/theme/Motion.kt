package com.ruizurraca.healthmanager.ui.theme

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset

/**
 * Material 3 Expressive motion for the app.
 *
 * Expressive motion is spring-based rather than duration-based: movement is described
 * by stiffness and damping, so an interrupted animation retains its velocity instead of
 * snapping. The specs below are the app's shared vocabulary — screens and components
 * should reach for these rather than hand-rolling `tween`s, so everything decelerates
 * with the same character.
 *
 * Two families, following the Material spec:
 * - **Spatial** springs are slightly under-damped, so movement overshoots a little and
 *   settles. Use for anything that changes position or size.
 * - **Effects** springs are critically damped (no overshoot). Use for colour, alpha and
 *   other non-spatial properties, where a bounce would read as a glitch.
 */
object Motion {

    /** Default spatial spring: the standard choice for position and size changes. */
    fun <T> spatial(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.8f,
        stiffness = 380f
    )

    /** Faster spatial spring for small, frequent movements such as press feedback. */
    fun <T> spatialFast(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.85f,
        stiffness = 800f
    )

    /** Slower, more pronounced spatial spring for large surfaces entering the screen. */
    fun <T> spatialSlow(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.75f,
        stiffness = 200f
    )

    /** Non-spatial spring for colour and alpha — critically damped, so it never overshoots. */
    fun <T> effects(): FiniteAnimationSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 500f
    )

    /** Scale applied to a card while it is pressed. */
    const val PRESSED_SCALE = 0.97f
}

// -----------------------------------------------------------------------------
// Navigation transitions
//
// A forward navigation slides the incoming screen in from the trailing edge while the
// outgoing screen slides a shorter distance in the same direction and fades — the
// shared-axis pattern. Going back mirrors it. The offsets are fractions of the screen
// width so the effect is consistent across device sizes.
// -----------------------------------------------------------------------------

/** How far the outgoing screen travels, relative to the incoming one. */
private const val OUTGOING_TRAVEL_FRACTION = 0.25f

fun AnimatedContentTransitionScope<*>.forwardEnter(): EnterTransition =
    slideInHorizontally(animationSpec = Motion.spatial()) { width -> width } +
        fadeIn(animationSpec = Motion.effects())

fun AnimatedContentTransitionScope<*>.forwardExit(): ExitTransition =
    slideOutHorizontally(animationSpec = Motion.spatial()) { width ->
        -(width * OUTGOING_TRAVEL_FRACTION).toInt()
    } + fadeOut(animationSpec = Motion.effects())

fun AnimatedContentTransitionScope<*>.backEnter(): EnterTransition =
    slideInHorizontally(animationSpec = Motion.spatial()) { width ->
        -(width * OUTGOING_TRAVEL_FRACTION).toInt()
    } + fadeIn(animationSpec = Motion.effects())

fun AnimatedContentTransitionScope<*>.backExit(): ExitTransition =
    slideOutHorizontally(animationSpec = Motion.spatial()) { width -> width } +
        fadeOut(animationSpec = Motion.effects())

/**
 * Entrance for a floating action button that appears only once its screen has data.
 * Scaling from the centre reads as the button growing into place rather than sliding
 * in from nowhere.
 */
fun fabEnter(): EnterTransition =
    scaleIn(animationSpec = Motion.spatial(), initialScale = 0.6f) +
        fadeIn(animationSpec = Motion.effects())

fun fabExit(): ExitTransition =
    scaleOut(animationSpec = Motion.spatialFast(), targetScale = 0.6f) +
        fadeOut(animationSpec = Motion.effects())

/** Vertical slide used when content within a screen swaps in place. */
fun contentSwapOffset(height: Int): IntOffset = IntOffset(0, height / 8)
