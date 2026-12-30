package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview

/**
 * DESIGN §14.6: the only card, for the dashboard, the lists, the details and the settings rows.
 *
 * A clickable card is a Material `Card(onClick = …)`, so the ripple follows the card's corners and the
 * card is one node with one click action. An inert card is the overload with no `onClick`, so it
 * exposes **no** click action: a screen reader never announces an action that goes nowhere.
 *
 * Hierarchy is the tone of the fill (§14.1), not a border: the card is `surfaceContainerLow` over the
 * screen's `background`, flat, and it takes no accent. The accent lives in the content that needs it.
 */
@Composable
fun HmCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    /** The node's test tag. A parameter, not a `Modifier.testTag` at the call site: two tags on one node
     * resolve to whichever `semantics` modifier ran first, which is invisible in a test failure. */
    tag: String = "hm.card",
    /** `largeIncreased` by default; a row inside a list group passes its position's shape (§14.6). */
    shape: Shape = MaterialTheme.shapes.largeIncreased,
    contentPadding: PaddingValues = PaddingValues(HmSpacing.cardPadding),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    val body: @Composable ColumnScope.() -> Unit = {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(HmSpacing.halfStep),
            content = content,
        )
    }
    if (onClick == null) {
        Card(
            modifier = modifier.fillMaxWidth().testTag(tag),
            shape = shape,
            colors = colors,
            elevation = CardDefaults.cardElevation(defaultElevation = HmElevation.flat),
            content = body,
        )
    } else {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth().testTag(tag),
            shape = shape,
            colors = colors,
            elevation = CardDefaults.cardElevation(defaultElevation = HmElevation.flat),
            content = body,
        )
    }
}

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
                HmCard(onClick = {}) {
                    Text("STEPS", style = HmType.cardLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("8,432", style = HmType.cardValue, color = MaterialTheme.colorScheme.onSurface)
                }
                HmCard(onClick = null) {
                    Text("WEIGHT", style = HmType.cardLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("72.4 kg", style = HmType.cardValue, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
