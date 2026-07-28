package com.ruizurraca.healthmanager.presentation.ui.components

import android.annotation.SuppressLint
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ruizurraca.healthmanager.ui.theme.ChampagneGold
import com.ruizurraca.healthmanager.ui.theme.Dimens
import com.ruizurraca.healthmanager.ui.theme.DisplaySerifFontFamily
import com.ruizurraca.healthmanager.ui.theme.HairlineBorder
import com.ruizurraca.healthmanager.ui.theme.LightDarkPreview
import com.ruizurraca.healthmanager.ui.theme.Motion
import com.ruizurraca.healthmanager.ui.theme.OnSurface
import com.ruizurraca.healthmanager.ui.theme.OnSurfaceVariant
import com.ruizurraca.healthmanager.ui.theme.SurfaceContainer
import com.ruizurraca.healthmanager.ui.theme.SurfaceElevated
import com.ruizurraca.healthmanager.ui.theme.ThemedPreview

/**
 * BespokeCard provides a high-end, subtle glass-bordered container for content
 * replacing standard material design elevated cards.
 */
@Composable
fun BespokeCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Dimens.cornerRadiusExtraLarge),
    borderColor: Color = HairlineBorder,
    borderWidth: Dp = Dimens.borderWidthHairline,
    backgroundColor: Color = SurfaceContainer,
    gradientBrush: Brush? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    // Interactive cards compress slightly while held. The spring keeps the release
    // from snapping back, which is what gives the press its expressive character.
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) Motion.PRESSED_SCALE else 1f,
        animationSpec = Motion.spatialFast(),
        label = "cardPressScale"
    )

    val cardModifier = modifier
        .then(
            if (onClick != null) {
                Modifier.graphicsLayer { scaleX = scale; scaleY = scale }
            } else {
                Modifier
            }
        )
        .clip(shape)
        .then(
            if (gradientBrush != null) {
                Modifier.background(brush = gradientBrush, shape = shape)
            } else {
                Modifier.background(color = backgroundColor, shape = shape)
            }
        )
        .border(width = borderWidth, color = borderColor, shape = shape)
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
            } else {
                Modifier
            }
        )
        .padding(Dimens.spacingLarge)

    Column(
        modifier = cardModifier,
        content = content
    )
}

/**
 * High-impact Editorial Hero Card for featured metrics or dashboard overview.
 */
@Composable
fun BespokeHeroCard(
    title: String,
    subtitle: String,
    value: String,
    unit: String,
    accentColor: Color = ChampagneGold,
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier,
    badgeText: String? = null,
    onClick: (() -> Unit)? = null,
    extraContent: (@Composable ColumnScope.() -> Unit)? = null
) {
    val gradient = Brush.linearGradient(
        colors = listOf(
            SurfaceElevated,
            SurfaceContainer,
            accentColor.copy(alpha = 0.08f)
        )
    )

    BespokeCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.cornerRadiusLuxury),
        borderColor = accentColor.copy(alpha = 0.25f),
        borderWidth = Dimens.borderWidthMedium,
        gradientBrush = gradient,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Spacer(modifier = Modifier.height(Dimens.spacingExtraSmall))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
            }

            if (badgeText != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(Dimens.cornerRadiusPill))
                        .background(accentColor.copy(alpha = 0.12f))
                        .border(
                            width = Dimens.borderWidthHairline,
                            color = accentColor.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(Dimens.cornerRadiusPill)
                        )
                        .padding(
                            horizontal = Dimens.spacingMediumLarge,
                            vertical = Dimens.spacingSmall
                        )
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(Dimens.spacingMediumLarge))

        Row(
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = value,
                fontFamily = DisplaySerifFontFamily,
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                color = OnSurface,
                lineHeight = 44.sp
            )
            if (unit.isNotEmpty()) {
                Spacer(modifier = Modifier.width(Dimens.spacingSmall))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.titleMedium,
                    color = OnSurfaceVariant,
                    modifier = Modifier.padding(bottom = Dimens.spacingSmall)
                )
            }
        }

        if (extraContent != null) {
            Spacer(modifier = Modifier.height(Dimens.spacingMediumLarge))
            extraContent()
        }
    }
}

/**
 * Editorial Metric Tile for asymmetric 2-column grid.
 */
@Composable
fun BespokeMetricTile(
    title: String,
    value: String,
    unit: String,
    accentColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    BespokeCard(
        modifier = modifier,
        shape = RoundedCornerShape(Dimens.cornerRadiusExtraLarge),
        borderColor = accentColor.copy(alpha = 0.2f),
        borderWidth = Dimens.borderWidthHairline,
        backgroundColor = SurfaceElevated,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.12f))
                    .border(
                        Dimens.borderWidthHairline,
                        accentColor.copy(alpha = 0.3f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = OnSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(modifier = Modifier.height(Dimens.spacingMediumLarge))

        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = OnSurfaceVariant,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )

        Spacer(modifier = Modifier.height(Dimens.spacingExtraSmall))

        Row(
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = value,
                fontFamily = DisplaySerifFontFamily,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = OnSurface
            )
            if (unit.isNotEmpty()) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }

        if (subtitle != null) {
            Spacer(modifier = Modifier.height(Dimens.spacingSmall))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@LightDarkPreview
@Composable
private fun BespokeCardPreview() {
    ThemedPreview {
        BespokeCard(
            modifier = Modifier.padding(16.dp)
        ) {
            Text("Bespoke Card Content", color = OnSurface)
        }
    }
}

@LightDarkPreview
@Composable
private fun BespokeHeroCardPreview() {
    ThemedPreview {
        BespokeHeroCard(
            title = "Pasos",
            subtitle = "Objetivo diario 10,000",
            value = "8,420",
            unit = "pasos",
            badgeText = "Hoy",
            modifier = Modifier.padding(16.dp)
        )
    }
}

@LightDarkPreview
@Composable
private fun BespokeMetricTilePreview() {
    ThemedPreview {
        BespokeMetricTile(
            title = "Frecuencia Cardíaca",
            value = "72",
            unit = "bpm",
            accentColor = Color(0xFFF87171),
            icon = Icons.AutoMirrored.Filled.ArrowForward,
            subtitle = "Promedio hoy",
            onClick = {}
        )
    }
}
