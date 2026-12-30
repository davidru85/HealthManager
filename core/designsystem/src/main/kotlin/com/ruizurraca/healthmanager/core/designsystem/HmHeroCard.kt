package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview

/**
 * DESIGN §14.6: the hero of the dashboard and of every detail screen: the gradient of §14.1 painted over
 * `surfaceContainerLow`, no border, `extraLargeIncreased` and `heroPadding`.
 *
 * The gradient is the accent at 12 % over the card at the top-left and at 6 % at the bottom-right. In
 * left-to-right text a vertical gradient only reads as the diagonal the design asks for when the two
 * stops differ by 6 %; the visual verification of P18-10 is where that is judged.
 */
@Composable
fun HmHeroCard(
    accent: AccentKey,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    tag: String = "hm.hero",
    content: @Composable ColumnScope.() -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surfaceContainerLow
    val accentColor = hmAccent(accent)
    val shape = MaterialTheme.shapes.extraLargeIncreased
    val brush = Brush.verticalGradient(HmAccents.heroStops(accentColor, surface))
    val colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    val body: @Composable ColumnScope.() -> Unit = {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(brush, shape)
                    .padding(HmSpacing.heroPadding),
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

@Preview(name = "Hero, light", showBackground = true)
@Composable
private fun HmHeroLightPreview() = HmHeroBoard(dark = false)

@Preview(name = "Hero, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HmHeroDarkPreview() = HmHeroBoard(dark = true)

@Composable
private fun HmHeroBoard(dark: Boolean) {
    HmTheme(darkTheme = dark, dynamicColor = false) {
        androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(HmSpacing.screenMargin),
                verticalArrangement = Arrangement.spacedBy(HmSpacing.cardGap),
            ) {
                HmHeroCard(accent = AccentKey.STEPS, onClick = {}) {
                    Text("STEPS", style = HmType.cardLabel, color = hmAccent(AccentKey.STEPS))
                    HmCardCaption(text = "Steps today")
                    Text("8,432 steps", style = HmType.heroValue, color = MaterialTheme.colorScheme.onSurface)
                }
                HmHeroCard(accent = AccentKey.SLEEP) {
                    Text("SLEEP", style = HmType.cardLabel, color = hmAccent(AccentKey.SLEEP))
                    Text("7 h 12 min", style = HmType.heroValue, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
