package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmCard
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType

/**
 * The list and detail card, now the shared `HmCard` (DESIGN §3.9): one implementation for the
 * dashboard, the lists and the details, so six cards cannot drift into six radii.
 *
 * [onClick] stays nullable on purpose: a card that does not navigate must not expose a click action,
 * so a screen reader never announces one that goes nowhere.
 */
@Composable
fun MetricsCard(
    accent: AccentKey,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    HmCard(accent = accent, onClick = onClick, modifier = modifier, content = content)
}

/** An inert card: the weight list rows and any card with no destination. */
@Composable
fun MetricsStaticCard(
    accent: AccentKey,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) = HmCard(accent = accent, onClick = null, modifier = modifier, content = content)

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
                MetricsCard(accent = AccentKey.STEPS, onClick = {}) {
                    Text("TODAY", style = HmType.cardLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("12,345", style = HmType.cardValue, color = MaterialTheme.colorScheme.onSurface)
                }
                MetricsStaticCard(accent = AccentKey.WEIGHT) {
                    Text("72.4 kg", style = HmType.cardValue, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
