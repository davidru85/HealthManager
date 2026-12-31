package com.ruizurraca.healthmanager.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.ui.R
import com.ruizurraca.healthmanager.core.designsystem.R as DsR

/**
 * The mockup's floating AI pill. Without [onClick] it is inert: not a button, no click action, announced as
 * disabled. With it, it is a filled button. Call sites do not change when the action arrives.
 */
@Composable
fun AiPill(
    modifier: Modifier = Modifier,
    kind: AiPillKind = AiPillKind.ANALYSIS,
    onClick: (() -> Unit)? = null,
) {
    val label =
        stringResource(
            when (kind) {
                AiPillKind.ANALYSIS -> R.string.ai_analysis
                AiPillKind.ASK -> R.string.ai_ask
            },
        )
    val scheme = MaterialTheme.colorScheme
    if (onClick == null) {
        Surface(
            modifier =
                modifier
                    .testTag("metrics.ai_pill")
                    .clearAndSetSemantics {
                        contentDescription = label
                        disabled()
                    },
            shape = CircleShape,
            color = AiPillTones.aiPillFill(scheme),
            border = BorderStroke(HmShape.cardBorder, AiPillTones.aiPillBorder(scheme)),
        ) {
            AiPillContent(label, AiPillTones.aiPillContent(scheme))
        }
    } else {
        Surface(
            onClick = onClick,
            modifier =
                modifier
                    .testTag("metrics.ai_pill")
                    .heightIn(min = HmShape.minTouchTarget)
                    // The label text, merged into the button, is its accessible name.
                    .semantics { role = Role.Button },
            shape = CircleShape,
            color = AiPillTones.aiPillActiveFill(scheme),
        ) {
            AiPillContent(label, AiPillTones.aiPillActiveContent(scheme))
        }
    }
}

@Composable
private fun AiPillContent(
    label: String,
    tint: Color,
) {
    Row(
        modifier = Modifier.padding(horizontal = HmSpacing.cardGap, vertical = HmSpacing.grid),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HmSpacing.grid),
    ) {
        Icon(
            painter = painterResource(DsR.drawable.ic_sparkle),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(HmShape.iconSize),
        )
        Text(text = label, style = HmType.caption, color = tint)
    }
}

@Preview(name = "AI pill, light", showBackground = true)
@Preview(name = "AI pill, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AiPillPreview() {
    HmTheme {
        Column(verticalArrangement = Arrangement.spacedBy(HmSpacing.grid)) {
            AiPill()
            AiPill(kind = AiPillKind.ASK)
            AiPill(onClick = {})
            AiPill(kind = AiPillKind.ASK, onClick = {})
        }
    }
}
