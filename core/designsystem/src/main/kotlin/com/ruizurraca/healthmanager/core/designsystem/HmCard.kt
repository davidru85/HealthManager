package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * DESIGN §3.9: the only card, for the dashboard, the lists and the details, the steps hero included.
 *
 * A clickable card is a Material `Card(onClick = …)`, so the ripple follows the 28 dp corners and the
 * card is one node with one click action. An inert card is the overload with no `onClick`, so it
 * exposes **no** click action: a screen reader never announces an action that goes nowhere.
 *
 * Flat by design: `outline` fill, no elevation, separation from the accent border.
 */
@Composable
fun HmCard(
    accent: AccentKey,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    /** The node's test tag. A parameter, not a `Modifier.testTag` at the call site: two tags on one node
     * resolve to whichever `semantics` modifier ran first, which is invisible in a test failure. */
    tag: String = "hm.card",
    content: @Composable ColumnScope.() -> Unit,
) {
    val border = BorderStroke(HmShape.cardBorder, hmAccent(accent).copy(alpha = HmAccents.CARD_BORDER_ALPHA))
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    val shape = MaterialTheme.shapes.extraLarge
    val body: @Composable ColumnScope.() -> Unit = {
        Column(
            modifier = Modifier.padding(HmSpacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(HmSpacing.grid),
            content = content,
        )
    }
    if (onClick == null) {
        Card(
            modifier = modifier.fillMaxWidth().testTag(tag),
            shape = shape,
            colors = colors,
            elevation = CardDefaults.cardElevation(defaultElevation = NO_ELEVATION),
            border = border,
            content = body,
        )
    } else {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth().testTag(tag),
            shape = shape,
            colors = colors,
            elevation = CardDefaults.cardElevation(defaultElevation = NO_ELEVATION),
            border = border,
            content = body,
        )
    }
}

private val NO_ELEVATION = 0.dp

@Preview(name = "Card, light", showBackground = true)
@Composable
private fun HmCardLightPreview() = HmCardBoard(dark = false)

@Preview(name = "Card, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HmCardDarkPreview() = HmCardBoard(dark = true)

@Composable
private fun HmCardBoard(dark: Boolean) {
    HmTheme(darkTheme = dark, dynamicColor = false) {
        androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(HmSpacing.screenMargin),
                verticalArrangement = Arrangement.spacedBy(HmSpacing.cardGap),
            ) {
                HmCard(accent = AccentKey.STEPS, onClick = {}) {
                    Text("STEPS", style = HmType.cardLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("8,432", style = HmType.cardValue, color = MaterialTheme.colorScheme.onSurface)
                }
                HmCard(accent = AccentKey.WEIGHT, onClick = null) {
                    Text("WEIGHT", style = HmType.cardLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("72.4 kg", style = HmType.cardValue, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
