package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp

/**
 * §3.4: system font families only, so there is no font licence to track. The serif is reserved for
 * the screen title; values use sans-serif bold because a system serif cannot guarantee a distinct
 * zero for tabular figures.
 *
 * Every size is `sp` and wraps: the design requires surviving 200 % font scale, which means no
 * single-line enforcement anywhere in the theme.
 */
object HmType {
    val eyebrow =
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.5.sp,
        )

    val title =
        TextStyle(
            fontFamily = FontFamily.Serif,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Start,
        )

    val heroValue =
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 56.sp,
            fontWeight = FontWeight.Bold,
        )

    val cardValue =
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
        )

    val unit =
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
        )

    val cardLabel =
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp,
        )

    val caption =
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
        )

    val body =
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 16.sp,
            fontWeight = FontWeight.Normal,
        )

    /**
     * Material's own roles are mapped onto the tokens above so a `MaterialTheme` consumer
     * (buttons, text fields) inherits the same sizes instead of Material's defaults.
     */
    fun typography(): Typography =
        Typography(
            displayLarge = heroValue,
            headlineLarge = title,
            headlineMedium = cardValue,
            labelLarge = body,
            labelMedium = unit,
            labelSmall = cardLabel,
            bodyLarge = body,
            bodyMedium = caption,
        )
}
