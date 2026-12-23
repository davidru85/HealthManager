package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.model.DATA_TYPE_ORDER
import com.ruizurraca.healthmanager.core.model.HealthDataType

/**
 * The retention question after a revocation. It names the affected types and offers both answers;
 * "keep" is the safe default because the data is the user's until they say otherwise.
 */
@Composable
fun RevocationPromptRow(
    types: List<HealthDataType>,
    inFlight: Boolean,
    onKeep: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth().testTag("settings.revoked.row"),
        shape = RoundedCornerShape(HmShape.CARD_RADIUS.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(HmShape.CARD_BORDER.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(HmSpacing.CARD_PADDING.dp)) {
            Text(
                text = stringResource(R.string.settings_revoked_title),
                style = HmType.cardLabel,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.settings_revoked_body, typeNames(types)),
                style = HmType.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("settings.revoked.body"),
            )
            Row {
                TextButton(
                    onClick = onKeep,
                    enabled = !inFlight,
                    modifier = Modifier.testTag("settings.revoked.keep"),
                ) {
                    Text(stringResource(R.string.settings_revoked_keep))
                }
                TextButton(
                    onClick = onDelete,
                    enabled = !inFlight,
                    modifier = Modifier.testTag("settings.revoked.delete"),
                ) {
                    Text(
                        text =
                            stringResource(
                                if (inFlight) R.string.settings_revoked_deleting else R.string.settings_revoked_delete,
                            ),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

/** The affected types, named in the model's order and joined with a plain separator. */
@Composable
private fun typeNames(types: List<HealthDataType>): String {
    val labels = stringArrayResource(R.array.settings_type_names)
    val ordered = DATA_TYPE_ORDER.filter { it in types }
    return ordered.joinToString(", ") { labels[DATA_TYPE_ORDER.indexOf(it)] }
}

@Preview(name = "Revocation prompt", showBackground = true)
@Composable
private fun RevocationPromptRowPreview() {
    HmTheme {
        RevocationPromptRow(
            types = listOf(HealthDataType.STEPS, HealthDataType.SLEEP),
            inFlight = false,
            onKeep = {},
            onDelete = {},
        )
    }
}
