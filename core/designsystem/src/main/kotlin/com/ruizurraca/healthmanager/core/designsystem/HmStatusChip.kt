package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * DESIGN §14.6: the status chip of the permissions screen. `granted` fills with the weight accent at
 * 10 % (light) or 16 % (dark) and draws its text and a 20 dp check in that accent; the other state fills
 * with `surfaceContainer` and draws `onSurface`, so the two differ by tone **and** by glyph, never by
 * colour alone.
 */
@Composable
fun HmStatusChip(
    text: String,
    granted: Boolean,
    modifier: Modifier = Modifier,
    iconTag: String? = null,
) {
    val extended = LocalHmExtendedColors.current
    val accent = extended.accent(AccentKey.WEIGHT)
    val fill =
        if (granted) {
            accent.copy(alpha = HmAccents.statusChipAlpha(extended.dark))
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
    val content = if (granted) accent else MaterialTheme.colorScheme.onSurface
    Row(
        modifier =
            modifier
                .background(fill, MaterialTheme.shapes.large)
                .padding(horizontal = HmStatusChip.HORIZONTAL_PADDING, vertical = HmStatusChip.VERTICAL_PADDING),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HmStatusChip.ICON_GAP),
    ) {
        if (granted) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = content,
                modifier =
                    Modifier
                        .size(HmShape.iconSize)
                        .then(iconTag?.let { Modifier.testTag(it) } ?: Modifier),
            )
        }
        Text(text = text, style = HmType.unit, color = content)
    }
}

object HmStatusChip {
    /** DESIGN §14.6: 10 dp × 6 dp, 6 dp between the check and the text. */
    val HORIZONTAL_PADDING = 10.dp
    val VERTICAL_PADDING = 6.dp
    val ICON_GAP = 6.dp
}

@Preview(name = "Status chips, light", showBackground = true)
@Composable
private fun HmStatusChipLightPreview() = HmStatusChipBoard(dark = false)

@Preview(
    name = "Status chips, dark",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun HmStatusChipDarkPreview() = HmStatusChipBoard(dark = true)

@Composable
private fun HmStatusChipBoard(dark: Boolean) {
    HmTheme(darkTheme = dark, dynamicColor = false) {
        androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.background) {
            Row(
                modifier = Modifier.padding(HmSpacing.screenMargin),
                horizontalArrangement = Arrangement.spacedBy(HmSpacing.cardGap),
            ) {
                HmStatusChip(text = "Granted", granted = true)
                HmStatusChip(text = "Not granted", granted = false)
            }
        }
    }
}
