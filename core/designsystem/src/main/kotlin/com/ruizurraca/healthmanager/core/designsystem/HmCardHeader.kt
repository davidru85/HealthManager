package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource

/** A card's muted caption line: one style, five states, no repetition per call site. */
@Composable
fun HmCardCaption(
    text: String,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = HmType.caption,
) {
    Text(
        text = text,
        style = style,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/**
 * A dashboard card's top: the decorative type badge and the arrow exactly when the card can be opened,
 * then the label (DESIGN §5.2). One implementation, so six cards cannot drift into six arrow sizes or
 * six tag formats. The hero passes no [badge], draws no arrow: its accent label is the whole header.
 */
@Composable
fun HmCardHeader(
    label: String,
    accent: AccentKey,
    onOpenTag: String?,
    modifier: Modifier = Modifier,
    badge: Painter? = null,
    /** The badge node's test tag, when a card's test needs to see that its type icon is drawn. */
    badgeTag: String? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (badge != null) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                HmIconBadge(
                    icon = badge,
                    accent = accent,
                    modifier = badgeTag?.let { Modifier.testTag(it) } ?: Modifier,
                )
                Spacer(modifier = Modifier.weight(1f))
                if (onOpenTag != null) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_forward),
                        contentDescription = null,
                        tint = hmAccent(accent),
                        modifier = Modifier.size(HmShape.iconSize).testTag(onOpenTag),
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = HmType.cardLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (badge == null && onOpenTag != null) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_forward),
                    contentDescription = null,
                    tint = hmAccent(accent),
                    modifier = Modifier.size(HmShape.iconSize).testTag(onOpenTag),
                )
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Card header", showBackground = true)
@Composable
private fun HmCardHeaderPreview() {
    HmTheme {
        androidx.compose.foundation.layout.Column {
            HmCardHeader(
                label = "Steps",
                accent = AccentKey.STEPS,
                onOpenTag = "preview.open",
                badge = painterResource(R.drawable.ic_steps),
            )
            HmCardCaption(text = "Updated 5 minutes ago")
        }
    }
}
