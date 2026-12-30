package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * DESIGN §14.5: the two fades that must happen **in sequence** cannot be springs — a spring has no
 * start delay — so they are this project's own numbers. Everything else reads
 * `MaterialTheme.motionScheme`, and no screen writes a duration of its own.
 *
 * "Remove animations" needs nothing here: Compose scales every animation by the system animator scale,
 * so both fades collapse to an immediate change with no branch of ours (§14.5).
 */
object HmMotion {
    const val FADE_OUT_MILLIS = 90
    const val FADE_IN_MILLIS = 210
    const val FADE_THROUGH_INITIAL_SCALE = 0.92f

    /** DESIGN §14.8: the shared axis moves 30 dp, mirrored in right-to-left layouts by the caller. */
    val AXIS_OFFSET: Dp = 30.dp

    /** The leaving screen fades out first; `LinearEasing` so two screens crossing do not pulse. */
    fun fadeOutFirst(): FiniteAnimationSpec<Float> = tween(FADE_OUT_MILLIS, easing = LinearEasing)

    /** The arriving screen waits for [FADE_OUT_MILLIS] before fading in. */
    fun fadeInAfter(): FiniteAnimationSpec<Float> =
        tween(FADE_IN_MILLIS, delayMillis = FADE_OUT_MILLIS, easing = LinearEasing)
}
