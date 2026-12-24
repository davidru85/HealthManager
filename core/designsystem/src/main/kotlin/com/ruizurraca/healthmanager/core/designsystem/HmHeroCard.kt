package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp

/**
 * DESIGN §3.9: the hero of the dashboard and of every detail screen: the type accent border, and the
 * wash of §3.3 painted over `surface`.
 *
 * The gradient is `surface` at the top-left and the accent composited at 8 % over it at the
 * bottom-right. In left-to-right text a vertical gradient only reads as the diagonal the design asks
 * for when the two stops differ by 8 %; the visual verification of P14-08 is where that is judged.
 */
@Composable
fun HmHeroCard(
    accent: AccentKey,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    tag: String = "hm.hero",
    content: @Composable ColumnScope.() -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surface
    val accentColor = hmAccent(accent)
    val stroke = BorderStroke(HmShape.cardBorder, accentColor.copy(alpha = HmAccents.CARD_BORDER_ALPHA))
    val shape = MaterialTheme.shapes.extraLarge
    val brush = Brush.verticalGradient(HmAccents.heroStops(accentColor, surface))
    val colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    val body: @Composable ColumnScope.() -> Unit = {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(brush, RoundedCornerShape(HERO_CORNER))
                    .padding(HmSpacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(HmSpacing.halfStep),
            content = content,
        )
    }
    if (onClick == null) {
        Card(
            modifier = modifier.fillMaxWidth().testTag(tag),
            shape = shape,
            colors = colors,
            border = stroke,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            content = body,
        )
    } else {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth().testTag(tag),
            shape = shape,
            colors = colors,
            border = stroke,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            content = body,
        )
    }
}

/** Matches `HmShapes.extraLarge`, so a hero and a card cannot show two radii side by side. */
private val HERO_CORNER = 24.dp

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
