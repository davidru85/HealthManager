package com.ruizurraca.healthmanager.core.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/** DESIGN §14: the colour roles of the AI pill, disabled and enabled. */
object AiPillTones {
    fun aiPillFill(scheme: ColorScheme): Color = scheme.surfaceContainerLow

    fun aiPillBorder(scheme: ColorScheme): Color = scheme.outline

    fun aiPillContent(scheme: ColorScheme): Color = scheme.onSurfaceVariant

    fun aiPillActiveFill(scheme: ColorScheme): Color = scheme.primary

    fun aiPillActiveContent(scheme: ColorScheme): Color = scheme.onPrimary
}
