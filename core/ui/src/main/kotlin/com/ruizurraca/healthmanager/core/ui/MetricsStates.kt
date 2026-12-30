package com.ruizurraca.healthmanager.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.HmElevation
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTextButton
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.ui.R
import com.ruizurraca.healthmanager.core.designsystem.R as DsR

/**
 * The loading placeholder: static shapes, no shimmer and no spinner.
 *
 * The design forbids an all-screen loader, and this state lasts only until Room's first emission.
 */
@Composable
fun MetricsSkeletonCard(modifier: Modifier = Modifier) {
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .height(SKELETON_HEIGHT.dp)
                .testTag("metrics.skeleton"),
        shape = MaterialTheme.shapes.largeIncreased,
        color = MetricsTones.skeletonCard(MaterialTheme.colorScheme),
        tonalElevation = HmElevation.flat,
    ) {
        Column(
            modifier = Modifier.padding(HmSpacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(HmSpacing.grid),
        ) {
            // Two neutral bars, nothing animated: a pulse would be a spinner by another name.
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(SKELETON_FIRST_BAR_FRACTION)
                        .height(BAR_HEIGHT.dp)
                        .background(
                            MetricsTones.skeletonBar(MaterialTheme.colorScheme),
                            CircleShape,
                        ).testTag("metrics.skeleton.bar"),
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(SKELETON_SECOND_BAR_FRACTION)
                        .height(BAR_HEIGHT.dp)
                        .background(
                            MetricsTones.skeletonBar(MaterialTheme.colorScheme),
                            CircleShape,
                        ).testTag("metrics.skeleton.bar.second"),
            )
        }
    }
}

/** One centred line. Deliberately not a value: a type with no rows is not a type with zero. */
@Composable
fun MetricsNoRecords(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.no_records),
        style = HmType.body,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.fillMaxWidth().padding(vertical = HmSpacing.screenMargin).testTag("metrics.no_records"),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}

/**
 * "Not synced yet" (P16-25): a type that has never run, which is neither "no records" nor a failure.
 * One centred line, no retry button; the process-level trigger owns the first sync.
 */
@Composable
fun MetricsNotSynced(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.metrics_not_synced),
        style = HmType.body,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = HmSpacing.screenMargin)
                .testTag("metrics.not_synced"),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}

/** Lock, caption and the one button that can fix it. */
@Composable
fun MetricsPermission(
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = HmSpacing.cardGap).testTag("metrics.permission"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HmSpacing.grid),
    ) {
        Icon(
            painter = painterResource(DsR.drawable.ic_lock),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(HmShape.iconSize),
        )
        Text(
            text = stringResource(R.string.permission_needed),
            style = HmType.body,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        HmTextButton(onClick = onGrant, modifier = Modifier.testTag("metrics.grant")) {
            Text(stringResource(R.string.grant_access))
        }
    }
}

/**
 * A non-blocking banner. It sits above the content it explains, never over it: the cache stays readable
 * while the user decides what to do.
 */
@Composable
fun MetricsBanner(
    text: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().testTag("metrics.banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HmSpacing.grid),
    ) {
        Text(
            text = text,
            style = HmType.caption,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onAction != null) {
            HmTextButton(onClick = onAction, modifier = Modifier.testTag("metrics.banner_action")) {
                Text(actionLabel)
            }
        }
    }
}

private const val SKELETON_HEIGHT = 96
private const val BAR_HEIGHT = 14
private const val SKELETON_FIRST_BAR_FRACTION = 0.35f
private const val SKELETON_SECOND_BAR_FRACTION = 0.6f

@Preview(name = "Skeleton, light", showBackground = true)
@Preview(name = "Skeleton, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MetricsSkeletonPreview() {
    HmTheme { MetricsSkeletonCard() }
}

@Preview(name = "No records, light", showBackground = true)
@Preview(name = "No records, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MetricsNoRecordsPreview() {
    HmTheme { MetricsNoRecords() }
}

@Preview(name = "Not synced, light", showBackground = true)
@Preview(name = "Not synced, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MetricsNotSyncedPreview() {
    HmTheme { MetricsNotSynced() }
}

@Preview(name = "Permission, light", showBackground = true)
@Preview(name = "Permission, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MetricsPermissionPreview() {
    HmTheme { MetricsPermission(onGrant = {}) }
}

@Preview(name = "Banner, light", showBackground = true)
@Preview(name = "Banner, dark", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MetricsBannerPreview() {
    HmTheme { MetricsBanner(text = "Could not refresh. Showing saved data.", actionLabel = "Retry", onAction = {}) }
}
