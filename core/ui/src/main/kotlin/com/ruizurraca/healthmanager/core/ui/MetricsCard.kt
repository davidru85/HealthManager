package com.ruizurraca.healthmanager.core.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmCard
import com.ruizurraca.healthmanager.core.designsystem.HmGroupPosition
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.core.designsystem.shape

/**
 * The list and detail card, now the shared `HmCard` (DESIGN §3.9): one implementation for the
 * dashboard, the lists and the details, so six cards cannot drift into six radii.
 *
 * [onClick] stays nullable on purpose: a card that does not navigate must not expose a click action,
 * so a screen reader never announces one that goes nowhere.
 */
@Composable
fun MetricsCard(
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    HmCard(onClick = onClick, modifier = modifier, content = content)
}

/** An inert card: the weight list rows and any card with no destination. */
@Composable
fun MetricsStaticCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) = HmCard(onClick = null, modifier = modifier, content = content)

@Preview(name = "Card, light", showBackground = true)
@Composable
private fun MetricsCardLightPreview() = MetricsCardBoard(dark = false)

@Preview(name = "Card, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MetricsCardDarkPreview() = MetricsCardBoard(dark = true)

@Composable
private fun MetricsCardBoard(dark: Boolean) {
    HmTheme(darkTheme = dark, dynamicColor = false) {
        androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.background) {
            androidx.compose.foundation.layout.Column {
                MetricsCard(onClick = {}) {
                    Text("TODAY", style = HmType.cardLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("12,345", style = HmType.cardValue, color = MaterialTheme.colorScheme.onSurface)
                }
                MetricsStaticCard {
                    Text("72.4 kg", style = HmType.cardValue, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

/**
 * DESIGN §6.3 and §14.6, the list row: a card with the `rowLabel` in the type accent, the `listValue`
 * headline, the caption lines, and a chevron centred at the end **only** when the row opens something.
 * One implementation, so the six lists cannot drift into six row shapes, and [position] is the only
 * difference between the rows of one group.
 */
@Composable
fun MetricsListRow(
    accent: AccentKey,
    label: String,
    headline: String,
    captions: List<String>,
    onClick: (() -> Unit)?,
    tag: String,
    modifier: Modifier = Modifier,
    /** Where the row sits in its group: the two ends carry 24 dp, the inner corners 8 dp (§14.3). */
    position: HmGroupPosition = HmGroupPosition.ONLY,
    headlineTag: String? = null,
    captionTags: List<String?> = emptyList(),
    chevronTag: String? = null,
) {
    HmCard(
        onClick = onClick,
        modifier = modifier,
        tag = tag,
        shape = position.shape(),
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = HmType.rowLabel, color = hmAccent(accent))
                Text(
                    text = headline,
                    style = HmType.listValue,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = headlineTag?.let { Modifier.testTag(it) } ?: Modifier,
                )
                captions.forEachIndexed { index, caption ->
                    Text(
                        text = caption,
                        style = HmType.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = captionTags.getOrNull(index)?.let { Modifier.testTag(it) } ?: Modifier,
                    )
                }
            }
            if (onClick != null) {
                androidx.compose.material3.Icon(
                    painter =
                        androidx.compose.ui.res.painterResource(
                            com.ruizurraca.healthmanager.core.designsystem.R.drawable.ic_chevron_right,
                        ),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier =
                        Modifier
                            .size(HmShape.iconSize)
                            .then(chevronTag?.let { Modifier.testTag(it) } ?: Modifier),
                )
            }
        }
    }
}
