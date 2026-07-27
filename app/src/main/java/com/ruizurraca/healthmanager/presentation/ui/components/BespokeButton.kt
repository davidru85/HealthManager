package com.ruizurraca.healthmanager.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruizurraca.healthmanager.ui.theme.ChampagneGold
import com.ruizurraca.healthmanager.ui.theme.ChampagneLight
import com.ruizurraca.healthmanager.ui.theme.Dimens
import com.ruizurraca.healthmanager.ui.theme.GlassBorder
import com.ruizurraca.healthmanager.ui.theme.HairlineBorder
import com.ruizurraca.healthmanager.ui.theme.LightDarkPreview
import com.ruizurraca.healthmanager.ui.theme.OnSurface
import com.ruizurraca.healthmanager.ui.theme.OnSurfaceVariant
import com.ruizurraca.healthmanager.ui.theme.SurfaceElevated
import com.ruizurraca.healthmanager.ui.theme.SurfacePrimary
import com.ruizurraca.healthmanager.ui.theme.ThemedPreview

/**
 * Champagne Primary Button with luxury metallic gradient fill.
 */
@Composable
fun ChampagneButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(Dimens.cornerRadiusPill)
    val backgroundBrush = if (enabled) {
        Brush.horizontalGradient(listOf(ChampagneGold, ChampagneLight))
    } else {
        Brush.horizontalGradient(listOf(SurfaceElevated, SurfaceElevated))
    }

    val contentColor = if (enabled) SurfacePrimary else OnSurfaceVariant

    Box(
        modifier = modifier
            .clip(shape)
            .background(brush = backgroundBrush)
            .then(
                if (enabled) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = Dimens.spacingHuge, vertical = Dimens.spacingMediumLarge),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.padding(end = Dimens.spacingMedium)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }
    }
}

/**
 * Glassmorphic Secondary Button with refined hairline border.
 */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    borderColor: Color = GlassBorder
) {
    val shape = RoundedCornerShape(Dimens.cornerRadiusPill)

    Box(
        modifier = modifier
            .clip(shape)
            .background(SurfaceElevated.copy(alpha = 0.6f))
            .border(Dimens.borderWidthHairline, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.spacingLarge, vertical = Dimens.spacingMediumLarge),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ChampagneGold,
                    modifier = Modifier.padding(end = Dimens.spacingSmall)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = OnSurface,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * Pill Option Selector for time ranges (7D, 1M, 1Y, ALL) or choices.
 */
@Composable
fun <T> PillSelector(
    options: List<T>,
    selectedOption: T,
    onOptionSelected: (T) -> Unit,
    optionLabel: (T) -> String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Dimens.cornerRadiusPill))
            .background(SurfaceElevated)
            .border(
                Dimens.borderWidthHairline,
                HairlineBorder,
                RoundedCornerShape(Dimens.cornerRadiusPill)
            )
            .padding(4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { option ->
            val isSelected = option == selectedOption
            val pillShape = RoundedCornerShape(Dimens.cornerRadiusPill)

            Box(
                modifier = Modifier
                    .clip(pillShape)
                    .then(
                        if (isSelected) {
                            Modifier
                                .background(ChampagneGold)
                                .padding(
                                    horizontal = Dimens.spacingLarge,
                                    vertical = Dimens.spacingSmall
                                )
                        } else {
                            Modifier
                                .clickable { onOptionSelected(option) }
                                .padding(
                                    horizontal = Dimens.spacingLarge,
                                    vertical = Dimens.spacingSmall
                                )
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = optionLabel(option),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) SurfacePrimary else OnSurfaceVariant,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@LightDarkPreview
@Composable
private fun ChampagneButtonPreview() {
    ThemedPreview {
        ChampagneButton(
            text = "Análisis IA",
            onClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@LightDarkPreview
@Composable
private fun GlassButtonPreview() {
    ThemedPreview {
        GlassButton(
            text = "Filtrar Rango",
            onClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@LightDarkPreview
@Composable
private fun PillSelectorPreview() {
    ThemedPreview {
        PillSelector(
            options = listOf("7D", "1M", "1Y", "TODO"),
            selectedOption = "7D",
            onOptionSelected = {},
            optionLabel = { it },
            modifier = Modifier.padding(16.dp)
        )
    }
}
