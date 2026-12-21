package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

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

/** A card is clickable exactly when it has a destination: one rule for every dashboard card. */
fun Modifier.hmCardClickable(onOpen: (() -> Unit)?): Modifier =
    if (onOpen != null) clickable(onClick = onOpen) else this

/**
 * A dashboard card's caption row: the label, and the arrow exactly when the card can be opened.
 * One implementation, so six cards cannot drift into six arrow sizes or six tag formats.
 */
@Composable
fun HmCardHeader(
    label: String,
    accent: Color,
    onOpenTag: String?,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = HmType.cardLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (onOpenTag != null) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_forward),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(HmShape.ICON_SIZE.dp).testTag(onOpenTag),
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Card header", showBackground = true)
@Composable
private fun HmCardHeaderPreview() {
    HmTheme {
        androidx.compose.foundation.layout.Column {
            HmCardHeader(label = "Steps", accent = hmAccent(AccentKey.STEPS), onOpenTag = "preview.open")
            HmCardCaption(text = "Updated 5 minutes ago")
        }
    }
}
