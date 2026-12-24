package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp

/**
 * §3.4: system font families only, so there is no font licence to track. The serif now carries the
 * screen title **and the large figures** (ADR-029); `lnum, tnum` keeps them lining and tabular so a
 * column of numbers aligns and the zero has the same width as every other digit. P14-08 verifies on a
 * device that the serif zero cannot be read as the letter "o".
 *
 * Every size is `sp` and wraps: the design requires surviving 200 % font scale, which means no
 * single-line enforcement anywhere in the theme.
 */
object HmType {
    val eyebrow =
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp,
        )

    val title =
        TextStyle(
            fontFamily = FontFamily.Serif,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Start,
        )

    val heroValue =
        TextStyle(
            fontFamily = FontFamily.Serif,
            fontSize = 44.sp,
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = FIGURES,
        )

    val cardValue =
        TextStyle(
            fontFamily = FontFamily.Serif,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = FIGURES,
        )

    /** The headline of a list row: sans, bold, tabular. */
    val listValue =
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = TABULAR,
        )

    /** A statistic or a label/value row: sans, bold, tabular. */
    val statValue =
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = TABULAR,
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
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
        )

    /** A list row's label, in the type accent, sentence case. */
    val rowLabel =
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )

    val caption =
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal,
        )

    val body =
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 16.sp,
            fontWeight = FontWeight.Normal,
        )

    /** §3.8 dialog titles: sans 24 sp semi-bold. */
    val headlineSmall =
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
        )

    /** §3.8 `titleLarge`: sans 22 sp semi-bold. */
    val titleLarge =
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
        )

    /** §3.8 `titleMedium`: sans 16 sp medium. */
    val titleMedium =
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
        )

    /** §3.8 `titleSmall`: sans 14 sp medium. */
    val titleSmall =
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
        )

    /** §3.8 `bodySmall`: sans 12 sp regular, for a caption that must not outweigh a label. */
    val bodySmall =
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
        )

    /**
     * §3.8: all fifteen type roles, so a Material component (dialog, snackbar, button, list item)
     * inherits the design's scale instead of the library's default. The expressive roles are left
     * alone: nothing in this app uses an expressive component.
     */
    fun typography(): Typography =
        Typography(
            displayLarge = heroValue,
            displayMedium = heroValue,
            displaySmall = heroValue,
            headlineLarge = title,
            headlineMedium = cardValue,
            headlineSmall = headlineSmall,
            titleLarge = titleLarge,
            titleMedium = titleMedium,
            titleSmall = titleSmall,
            bodyLarge = body,
            bodyMedium = caption,
            bodySmall = bodySmall,
            labelLarge = body,
            labelMedium = unit,
            labelSmall = cardLabel,
        )

    /** Lining and tabular figures, for the serif values (ADR-029). */
    private const val FIGURES = "lnum, tnum"

    /** Tabular only: the sans already has lining figures. */
    private const val TABULAR = "tnum"
}
