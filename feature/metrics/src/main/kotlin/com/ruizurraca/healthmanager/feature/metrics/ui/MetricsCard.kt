package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmAccents
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent

/**
 * The list and detail card: one accent-coloured border, the design's radius and padding, and either an
 * inert surface or a clickable one with a 48 dp target.
 *
 * [onClick] is nullable on purpose: a card that does not navigate must not expose a click action, so a
 * screen reader never announces one that goes nowhere.
 */
@Composable
fun MetricsCard(
    accent: AccentKey,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(HmShape.CARD_RADIUS.dp)
    val clickModifier =
        if (onClick == null) {
            Modifier
        } else {
            Modifier
                .defaultMinSize(minHeight = HmShape.MIN_TOUCH_TARGET.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics(mergeDescendants = true) { role = Role.Button }
        }
    Surface(
        modifier = modifier.fillMaxWidth().then(clickModifier),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(HmShape.CARD_BORDER.dp, hmAccent(accent).copy(alpha = HmAccents.CARD_BORDER_ALPHA)),
    ) {
        Column(
            modifier = Modifier.padding(HmSpacing.CARD_PADDING.dp),
            verticalArrangement = Arrangement.spacedBy(HmSpacing.GRID.dp),
            content = content,
        )
    }
}

/** An inert card: the weight list rows and any card with no destination. */
@Composable
fun MetricsStaticCard(
    accent: AccentKey,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) = MetricsCard(accent = accent, onClick = null, modifier = modifier, content = content)

@Preview(name = "Card, light", showBackground = true)
@Preview(name = "Card, dark", showBackground = true, backgroundColor = 0xFF0A0B12)
@Composable
private fun MetricsCardPreview() {
    HmTheme {
        MetricsCard(accent = AccentKey.STEPS, onClick = {}) {
            androidx.compose.material3.Text("Today", style = HmType.cardLabel)
            androidx.compose.material3.Text("12,345", style = HmType.cardValue)
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Static card", showBackground = true)
@Composable
private fun MetricsStaticCardPreview() {
    HmTheme {
        MetricsStaticCard(accent = AccentKey.WEIGHT) {
            androidx.compose.material3.Text("72.4 kg", style = HmType.cardValue)
        }
    }
}
