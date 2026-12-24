package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview

/**
 * DESIGN §3.9: the header every screen shares: an optional round back button, a gold eyebrow, the serif
 * title **on its own full-width row**, and round action buttons.
 *
 * The title row is not a layout preference: sharing it with the actions left the title the leftover
 * width, and at 200 % font scale it broke inside a word (QA-015). The eyebrow is drawn uppercase and
 * announced in sentence case, so a screen reader does not spell it out.
 */
@Composable
fun HmScreenHeader(
    eyebrow: String?,
    title: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    /** The title node's test tag: a screen that already tags its title keeps that name. */
    titleTag: String = HEADER_TITLE_TAG,
    /** The eyebrow node's test tag, for the same reason. */
    eyebrowTag: String = HEADER_EYEBROW_TAG,
) {
    androidx.compose.foundation.layout.Column(modifier = modifier.fillMaxWidth()) {
        if (leading != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                leading()
                Row(verticalAlignment = Alignment.CenterVertically, content = actions)
            }
            if (eyebrow != null) {
                HmEyebrow(
                    text = eyebrow,
                    modifier = Modifier.padding(top = HmSpacing.grid).testTag(eyebrowTag),
                )
            }
        } else if (eyebrow != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HmEyebrow(
                    text = eyebrow,
                    modifier = Modifier.weight(1f).testTag(eyebrowTag),
                )
                Row(verticalAlignment = Alignment.CenterVertically, content = actions)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                content = actions,
            )
        }
        Text(
            text = title,
            style = HmType.title,
            color = MaterialTheme.colorScheme.onSurface,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = HmSpacing.halfStep)
                    .semantics { heading() }
                    .testTag(titleTag),
        )
    }
}

internal const val HEADER_EYEBROW_TAG = "hm.header.eyebrow"
internal const val HEADER_TITLE_TAG = "hm.header.title"

/**
 * DESIGN §3.4: `eyebrow` draws uppercase with +1.2 sp tracking and speaks the string it was given.
 * [color] defaults to the fixed gold of §3.1-3.2; a card may pass its type accent instead.
 */
@Composable
fun HmEyebrow(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = HmEyebrow.defaultColor(LocalHmExtendedColors.current),
) {
    val spoken = text
    // The configuration is the observable source of the locale: reading `Locale.getDefault()` in a
    // composable is not recomposed on a language change and lint rejects it.
    val locale = LocalConfiguration.current.locales[0]
    Text(
        text = text.uppercase(locale),
        style = HmType.eyebrow,
        color = color,
        modifier = modifier.semantics { contentDescription = spoken },
    )
}

object HmEyebrow {
    /** §3.4: the gold `eyebrow` token of the current theme. */
    fun defaultColor(extended: HmExtendedColors): Color = extended.eyebrow
}

/**
 * DESIGN §3.5: a 48 dp circle with a `surface` fill, a 1 dp `outline` ring and a 20 dp icon; the only
 * action surface of a header. A disabled button exposes no click action, so a screen reader never
 * announces one that goes nowhere.
 */
@Composable
fun HmRoundIconButton(
    icon: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val ring = HmRoundIconButton.ringColor(MaterialTheme.colorScheme)
    val circle =
        modifier
            .size(HmShape.roundButtonSize)
            .border(width = HmShape.cardBorder, color = ring, shape = CircleShape)
    val colors =
        IconButtonDefaults.iconButtonColors(
            containerColor = HmRoundIconButton.fillColor(MaterialTheme.colorScheme),
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledContainerColor = HmRoundIconButton.fillColor(MaterialTheme.colorScheme),
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    val glyph: @Composable () -> Unit = {
        Icon(
            painter = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(HmShape.iconSize),
        )
    }
    if (enabled) {
        IconButton(onClick = onClick, modifier = circle, colors = colors, content = glyph)
    } else {
        // A Material `IconButton` with `enabled = false` keeps an `OnClick` action in its semantics
        // tree (it answers the click with nothing). That makes a screen reader announce a button that
        // goes nowhere, so the disabled state is the same circle with the `disabled` semantics and no
        // click action at all.
        Box(
            modifier =
                circle
                    .background(HmRoundIconButton.fillColor(MaterialTheme.colorScheme), CircleShape)
                    .semantics { disabled() },
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
                glyph()
            }
        }
    }
}

object HmRoundIconButton {
    /** §3.5: `surface` fill. */
    fun fillColor(scheme: androidx.compose.material3.ColorScheme): Color = scheme.surface

    /** §3.5: the 1 dp `outline` ring. */
    fun ringColor(scheme: androidx.compose.material3.ColorScheme): Color = scheme.outline
}

/**
 * DESIGN §3.5: a 40 dp circle, accent at 16 % (dark) / 10 % (light), a 1 dp ring at 45 %. Decorative:
 * the card's own text carries the meaning, so the badge has no description.
 */
@Composable
fun HmIconBadge(
    icon: Painter,
    accent: AccentKey,
    modifier: Modifier = Modifier,
) {
    val color = hmAccent(accent)
    val tones = HmIconBadge.tones(color, LocalHmExtendedColors.current.dark)
    Box(
        modifier =
            modifier
                .size(HmShape.iconBadgeSize)
                .background(tones.fill, CircleShape)
                .border(HmShape.cardBorder, tones.ring, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(HmShape.iconSize),
        )
    }
}

object HmIconBadge {
    fun tones(
        accent: Color,
        dark: Boolean,
    ): Tones =
        Tones(
            fill = accent.copy(alpha = if (dark) HmAccents.BADGE_FILL_ALPHA_DARK else HmAccents.BADGE_FILL_ALPHA_LIGHT),
            ring = accent.copy(alpha = HmAccents.BADGE_RING_ALPHA),
        )

    data class Tones(
        val fill: Color,
        val ring: Color,
    )
}

/**
 * DESIGN §3.4: `statValue` over `caption`, used by the detail heroes and the list chart cards. The
 * label wraps above the value at 200 % font scale rather than clipping.
 */
@Composable
fun HmStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    alignment: Alignment.Horizontal = Alignment.Start,
) {
    val horizontal =
        when (alignment) {
            Alignment.CenterHorizontally -> TextAlign.Center
            Alignment.End -> TextAlign.End
            else -> TextAlign.Start
        }
    androidx.compose.foundation.layout.Column(
        modifier = modifier.heightIn(min = HmSpacing.halfStep),
        horizontalAlignment = alignment,
    ) {
        Text(
            text = label,
            style = HmType.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = horizontal,
        )
        Text(
            text = value,
            style = HmType.statValue,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = horizontal,
        )
    }
}

/**
 * DESIGN §12: colour is never the only carrier, so every series carries its name next to its swatch.
 * `FlowRow` so the entries wrap instead of shrinking below 48 dp of touchable surface.
 */
@Composable
fun HmLegend(
    entries: List<Pair<Color, String>>,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HmSpacing.cardGap),
        verticalArrangement = Arrangement.spacedBy(HmSpacing.halfStep),
    ) {
        entries.forEach { (color, label) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier =
                        Modifier
                            .padding(end = HmSpacing.halfStep)
                            .size(HmShape.legendSwatch)
                            .background(color, CircleShape),
                )
                Text(text = label, style = HmType.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Preview(name = "Header, light", showBackground = true)
@Composable
private fun HmScreenHeaderLightPreview() = HeaderBoard(dark = false)

@Preview(
    name = "Header, dark",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun HmScreenHeaderDarkPreview() = HeaderBoard(dark = true)

@Composable
private fun HeaderBoard(dark: Boolean) {
    HmTheme(darkTheme = dark, dynamicColor = false) {
        androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.background) {
            androidx.compose.foundation.layout.Column(
                modifier = Modifier.padding(HmSpacing.screenMargin),
                verticalArrangement = Arrangement.spacedBy(HmSpacing.sectionGap),
            ) {
                HmScreenHeader(eyebrow = "My health today", title = "Health Manager")
                HmScreenHeader(
                    eyebrow = "Telemetry and metrics",
                    title = "Steps",
                    leading = {
                        HmRoundIconButton(
                            icon =
                                androidx.compose.ui.res
                                    .painterResource(R.drawable.ic_back),
                            contentDescription = "Back",
                            onClick = {},
                        )
                    },
                    actions = {
                        HmRoundIconButton(
                            icon =
                                androidx.compose.ui.res
                                    .painterResource(R.drawable.ic_refresh),
                            contentDescription = "Refresh",
                            onClick = {},
                        )
                    },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(HmSpacing.cardGap)) {
                    HmStat(label = "Average", value = "8,432")
                    HmStat(label = "Best", value = "11,208", alignment = Alignment.End)
                }
                HmLegend(entries = listOf(HmDarkColors.eyebrow to "Per hour", HmDarkColors.primary to "Total"))
            }
        }
    }
}
