package com.ruizurraca.healthmanager.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale

/**
 * The scope `HmApp` provides; null outside it (a preview, a test of one route), which is what makes
 * [hmSharedContainer] a no-op there instead of a crash.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
internal val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/**
 * DESIGN §14.8: the whole destination screen shares bounds with its source card or row, scaled to the
 * width and aligned top centre, clipped to the source's shape. Outside `HmApp` it is `this`, so a preview
 * and a single-route test keep working and a missing scope never crashes.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun Modifier.hmSharedContainer(
    key: SharedContainerKey,
    visibility: AnimatedVisibilityScope?,
    shape: Shape,
    spec: FiniteAnimationSpec<Rect>,
): Modifier {
    val scope = LocalSharedTransitionScope.current
    if (scope == null || visibility == null) return this
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val settled = spec.settlingAtOnePixel()
    return with(scope) {
        this@hmSharedContainer.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = visibility,
            enter = fadeIn(effects),
            exit = fadeOut(effects),
            boundsTransform = BoundsTransform { _, _ -> settled },
            // The source card is not dimmed: the prototype's 12 % dim is deliberately out (§14.8).
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.FillWidth, Alignment.TopCenter),
            clipInOverlayDuringTransition = OverlayClip(shape),
        )
    }
}

/**
 * FIX-029: the theme's bounds springs carry no visibility threshold, so they run until they are within a
 * hundredth of a pixel, long after they look still, and the leaving screen keeps taking touches all that
 * time. Same damping and stiffness, finished at one pixel.
 */
private fun FiniteAnimationSpec<Rect>.settlingAtOnePixel(): FiniteAnimationSpec<Rect> =
    if (this is SpringSpec<Rect>) spring(dampingRatio, stiffness, Rect(1f, 1f, 1f, 1f)) else this
