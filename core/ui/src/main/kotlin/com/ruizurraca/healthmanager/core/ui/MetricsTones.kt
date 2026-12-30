package com.ruizurraca.healthmanager.core.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.ruizurraca.healthmanager.core.designsystem.HmExtendedColors

/**
 * DESIGN §3.9, §5.3, §6.3 and §14.1, as values: the list, detail, skeleton and AI-pill colours.
 *
 * They are pure functions of the theme so the rule can be asserted without a device. Capturing pixels
 * under Robolectric returns transparent, so a screenshot test here would prove nothing; what it would
 * miss is exactly what went wrong on `main` — a bar with no fill, and a pill whose label was
 * `surface` at 55 % alpha, which is invisible on a dark background.
 */
object MetricsTones {
    /** The list and detail frame: `background` fill, so no text can fall back to default black. */
    fun screenBackground(scheme: ColorScheme): Color = scheme.background

    /** The colour the frame hands its content: what an unstyled `Text` or `Icon` inherits. */
    fun screenContent(scheme: ColorScheme): Color = scheme.onSurface

    /** A skeleton bar is filled with `outline`: visible, and clearly not data. */
    fun skeletonBar(scheme: ColorScheme): Color = scheme.outline

    /** DESIGN §14.1: the skeleton is a card, so it takes the card tone. */
    fun skeletonCard(scheme: ColorScheme): Color = scheme.surfaceContainerLow

    /** The AI pill is disabled: the card tone, an `outline` border, `onSurfaceVariant` content. */
    fun aiPillFill(scheme: ColorScheme): Color = scheme.surfaceContainerLow

    fun aiPillBorder(scheme: ColorScheme): Color = scheme.outline

    fun aiPillContent(scheme: ColorScheme): Color = scheme.onSurfaceVariant

    /** A stale freshness line is a warning, not an error. */
    fun staleFreshness(extended: HmExtendedColors): Color = extended.warning

    fun freshFreshness(scheme: ColorScheme): Color = scheme.onSurfaceVariant
}
