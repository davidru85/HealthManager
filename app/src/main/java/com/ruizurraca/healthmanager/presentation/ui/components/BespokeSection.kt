package com.ruizurraca.healthmanager.presentation.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ruizurraca.healthmanager.ui.theme.ChampagneGold
import com.ruizurraca.healthmanager.ui.theme.Dimens
import com.ruizurraca.healthmanager.ui.theme.DisplaySerifFontFamily
import com.ruizurraca.healthmanager.ui.theme.LightDarkPreview
import com.ruizurraca.healthmanager.ui.theme.OnSurface
import com.ruizurraca.healthmanager.ui.theme.OnSurfaceVariant
import com.ruizurraca.healthmanager.ui.theme.ThemedPreview

/**
 * The editorial section label used across the app: uppercase, letter-spaced and
 * champagne-tinted. This is the same treatment the dashboard uses above its metric
 * grid and inside [BespokeHeroCard], so every screen reads as one system.
 */
@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    accentColor: Color = ChampagneGold
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = accentColor,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.8.sp,
        modifier = modifier
    )
}

/**
 * A [BespokeCard] introduced by a [SectionLabel] — the standard container for a chart
 * or a breakdown list on the detail screens.
 */
@Composable
fun BespokeSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    accentColor: Color = ChampagneGold,
    content: @Composable ColumnScope.() -> Unit
) {
    BespokeCard(modifier = modifier.fillMaxWidth()) {
        SectionLabel(text = title, accentColor = accentColor)
        Spacer(modifier = Modifier.height(Dimens.spacingMediumLarge))
        content()
    }
}

/**
 * Compact label/value tile for the stat rows under a chart. Mirrors the proportions of
 * [BespokeMetricTile] without the icon and navigation affordance.
 */
@Composable
fun BespokeStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accentColor: Color = ChampagneGold
) {
    BespokeCard(
        modifier = modifier,
        borderColor = accentColor.copy(alpha = 0.2f)
    ) {
        SectionLabel(text = label, accentColor = accentColor)
        Spacer(modifier = Modifier.height(Dimens.spacingSmall))
        Text(
            text = value,
            fontFamily = DisplaySerifFontFamily,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = OnSurface
        )
    }
}

@LightDarkPreview
@Composable
private fun SectionLabelPreview() {
    ThemedPreview {
        Column(modifier = Modifier.fillMaxWidth()) {
            SectionLabel(text = "Salud de hoy")
            Spacer(modifier = Modifier.height(Dimens.spacingMedium))
            Text("Contenido de la sección", color = OnSurfaceVariant)
        }
    }
}

@LightDarkPreview
@Composable
private fun BespokeSectionCardPreview() {
    ThemedPreview {
        BespokeSectionCard(title = "Pasos por hora") {
            Text("Aquí va el gráfico", color = OnSurfaceVariant)
        }
    }
}

@LightDarkPreview
@Composable
private fun BespokeStatTilePreview() {
    ThemedPreview {
        BespokeStatTile(label = "Hora pico", value = "18:00 - 19:00")
    }
}
