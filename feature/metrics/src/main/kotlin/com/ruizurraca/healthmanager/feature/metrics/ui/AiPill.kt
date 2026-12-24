package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.feature.metrics.R
import com.ruizurraca.healthmanager.core.designsystem.R as DsR

/**
 * The mockup's floating "AI analysis" pill, rendered **disabled** (Q8=B): AI analysis is post-MVP.
 *
 * It is not a Button and carries no click lambda, so there is no code path that could fire: adding the
 * action later replaces this body, not its call sites. The semantics say `disabled` so a screen reader
 * does not announce an action the app cannot perform.
 */
@Composable
fun AiPill(modifier: Modifier = Modifier) {
    val label = stringResource(R.string.ai_analysis)
    Surface(
        modifier =
            modifier
                .testTag("metrics.ai_pill")
                .semantics {
                    contentDescription = label
                    disabled()
                }.clearAndSetSemantics {
                    contentDescription = label
                    disabled()
                },
        shape = RoundedCornerShape(HmShape.minTouchTarget),
        color = MetricsTones.aiPillFill(MaterialTheme.colorScheme),
        border =
            androidx.compose.foundation.BorderStroke(
                HmShape.cardBorder,
                MetricsTones.aiPillBorder(MaterialTheme.colorScheme),
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = HmSpacing.cardGap, vertical = HmSpacing.grid),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HmSpacing.grid),
        ) {
            Icon(
                painter = painterResource(DsR.drawable.ic_sparkle),
                contentDescription = null,
                tint = MetricsTones.aiPillContent(MaterialTheme.colorScheme),
                modifier = Modifier.size(HmShape.iconSize),
            )
            Text(
                text = label,
                style = HmType.caption,
                color = MetricsTones.aiPillContent(MaterialTheme.colorScheme),
            )
        }
    }
}

@Preview(name = "AI pill, light", showBackground = true)
@Preview(name = "AI pill, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AiPillPreview() {
    HmTheme { AiPill() }
}
