package com.ruizurraca.healthmanager.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.ruizurraca.healthmanager.core.designsystem.EdgeToEdgeContent
import com.ruizurraca.healthmanager.core.designsystem.HmButton
import com.ruizurraca.healthmanager.core.designsystem.HmCard
import com.ruizurraca.healthmanager.core.designsystem.HmEyebrow
import com.ruizurraca.healthmanager.core.designsystem.HmRoundIconButton
import com.ruizurraca.healthmanager.core.designsystem.HmScreenHeader
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTextButton
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmGroupPosition
import com.ruizurraca.healthmanager.core.designsystem.hmSection
import com.ruizurraca.healthmanager.core.designsystem.shape
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.ui.AiConsentDialog
import com.ruizurraca.healthmanager.core.designsystem.R as DsR

/**
 * The settings surface: one row per data type with its state, and the manual sync.
 *
 * Every string comes from resources, so the screen is localised without the mapper knowing a
 * language. The error is a non-blocking row: the cached states stay visible underneath it.
 */

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onSyncNow: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
    onFrequency: (FrequencyChoice) -> Unit = {},
    onUnits: (com.ruizurraca.healthmanager.core.model.UnitSystem?) -> Unit = {},
    onMoveSource: (com.ruizurraca.healthmanager.core.model.HealthDataType, Int, Int) -> Unit = { _, _, _ -> },
    sources: Map<com.ruizurraca.healthmanager.core.model.HealthDataType, List<SourceRow>> = emptyMap(),
    dataActions: DataActions = DataActions.NONE,
    /** The published policy, from the single source in `:app`; null hides the row rather than faking it. */
    privacyUrl: String? = null,
    onOpenPrivacy: (String) -> Unit = {},
    /** P13-07: the design puts a round back button in Settings. `:app` pops the back stack. */
    onBack: () -> Unit = {},
    ai: AiSettingsUiState = AiSettingsUiState(),
    aiActions: AiSettingsActions = AiSettingsActions.NONE,
) {
    EdgeToEdgeContent(modifier = modifier) {
        DataDialogs(state, dataActions)
        if (ai.dialogVisible) AiConsentDialog(onAllow = aiActions.allow, onDecline = aiActions.decline)
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("settings.list"),
                // Screen margins are content padding, not a modifier around the list: the rows keep the
                // window's full width for their divider, ripple and touch target (DESIGN §6.2).
                contentPadding = PaddingValues(HmSpacing.screenMargin),
                // DESIGN §14.7: `cardGap` between sections, `groupGap` between the rows of a group.
                verticalArrangement = Arrangement.spacedBy(HmSpacing.groupGap),
            ) {
                hmSection(key = "header") {
                    HmScreenHeader(
                        eyebrow = null,
                        title = stringResource(R.string.settings_title),
                        leading = {
                            HmRoundIconButton(
                                icon = painterResource(DsR.drawable.ic_back),
                                contentDescription = stringResource(R.string.settings_back),
                                onClick = onBack,
                                modifier = Modifier.testTag("settings.back"),
                            )
                        },
                        titleTag = "settings.title",
                    )
                }
                errorItem(state.error, onDismissError)
                sections(
                    callbacks =
                        SettingsCallbacks(
                            onSyncNow = onSyncNow,
                            onFrequency = onFrequency,
                            onUnits = onUnits,
                            onMoveSource = onMoveSource,
                            onOpenPrivacy = onOpenPrivacy,
                        ),
                    state = state,
                    sources = sources,
                    dataActions = dataActions,
                    privacyUrl = privacyUrl,
                    ai = ai to aiActions,
                )
            }
        }
    }
}

/** DESIGN §6.2: each section is a gold eyebrow followed by one neutral-border card. */
private fun androidx.compose.foundation.lazy.LazyListScope.sections(
    callbacks: SettingsCallbacks,
    state: SettingsUiState,
    sources: Map<com.ruizurraca.healthmanager.core.model.HealthDataType, List<SourceRow>>,
    dataActions: DataActions,
    privacyUrl: String?,
    ai: Pair<AiSettingsUiState, AiSettingsActions>,
) {
    section(tag = "settings.heading.sync", titleRes = R.string.settings_sync_section) {
        Text(
            text = stringResource(R.string.settings_status_title),
            style = HmType.cardLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SettingsGroup(state.rows) { row, position -> SyncRow(row = row, position = position) }
        // DESIGN §14.7: the action is full width and **outside** any card, below the group.
        HmButton(
            onClick = callbacks.onSyncNow,
            enabled = state.canSyncNow,
            modifier = Modifier.fillMaxWidth().testTag("settings.sync_now_button"),
        ) {
            Text(
                stringResource(
                    if (state.canSyncNow) R.string.settings_sync_now else R.string.settings_syncing,
                ),
            )
        }
    }
    // DESIGN §14.7: the frequency has its own eyebrow now, with the disabled caption and four rows.
    section(tag = "settings.heading.frequency", titleRes = R.string.settings_frequency) {
        SettingsFrequencyBlock(values = state.values, onFrequency = callbacks.onFrequency)
    }
    // Only the types with a real per-source choice; steps and calories are aggregated.
    section(tag = "settings.heading.data", titleRes = R.string.settings_data_section) {
        SettingsUnitsBlock(values = state.values, onUnits = callbacks.onUnits)
        PRIORITY_TYPES.forEach { type ->
            SourcePrioritySection(
                type = type,
                sources = sources[type].orEmpty(),
                onMove = { from, to -> callbacks.onMoveSource(type, from, to) },
            )
        }
    }
    aiSection(ai.first, ai.second)
    dataControls(state, dataActions, privacyUrl, callbacks.onOpenPrivacy)
}

private fun androidx.compose.foundation.lazy.LazyListScope.errorItem(
    error: SettingsError?,
    onDismissError: () -> Unit,
) {
    error ?: return
    hmSection(key = "error") {
        Row(
            modifier = Modifier.fillMaxWidth().testTag("settings.error"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(error.copyRes()),
                style = HmType.caption,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
            )
            HmTextButton(onClick = onDismissError) { Text(stringResource(R.string.settings_dismiss)) }
        }
    }
}

/** The four types whose records can come from several apps (DESIGN, source priority). */
private val PRIORITY_TYPES =
    listOf(
        com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT,
        com.ruizurraca.healthmanager.core.model.HealthDataType.EXERCISE,
        com.ruizurraca.healthmanager.core.model.HealthDataType.SLEEP,
        com.ruizurraca.healthmanager.core.model.HealthDataType.HEART_RATE,
    )

@Composable
private fun DataDialogs(
    state: SettingsUiState,
    dataActions: DataActions,
) {
    if (state.unlinkDialogVisible || state.unlinkInFlight) {
        UnlinkDialog(
            inFlight = state.unlinkInFlight,
            onConfirm = dataActions.unlink,
            onDismiss = dataActions.dismissUnlink,
        )
    }
    if (state.wipeDialogVisible || state.wipeInFlight) {
        WipeDialog(
            inFlight = state.wipeInFlight,
            onConfirm = dataActions.wipe,
            onDismiss = dataActions.dismissWipe,
        )
    }
}

private fun SettingsError.copyRes(): Int =
    when (this) {
        SettingsError.SYNC_FAILED -> R.string.settings_error_sync

        SettingsError.WIPE_FAILED -> R.string.settings_error_wipe

        SettingsError.UNLINK_FAILED -> R.string.settings_unlink_error
    }

private fun androidx.compose.foundation.lazy.LazyListScope.dataControls(
    state: SettingsUiState,
    dataActions: DataActions,
    privacyUrl: String?,
    onOpenPrivacy: (String) -> Unit,
) {
    if (state.revocationTypes.isNotEmpty()) {
        hmSection(key = "revoked") {
            RevocationPromptRow(
                types = state.revocationTypes,
                inFlight = state.revocationInFlight,
                onKeep = dataActions.keepRevoked,
                onDelete = dataActions.deleteRevoked,
            )
        }
    }
    // DESIGN §14.7: Access and Privacy each draw their eyebrow and their groups of rows.
    section(tag = "settings.heading.access", titleRes = R.string.settings_access_section) {
        SettingsGroup(listOf(Unit)) { _, position ->
            HmCard(shape = position.shape(), tag = "settings.access.card") {
                HmTextButton(
                    onClick = dataActions.openUnlink,
                    modifier = Modifier.testTag("settings.unlink.open"),
                ) {
                    Text(stringResource(R.string.settings_unlink_action))
                }
            }
        }
    }
    section(tag = "settings.heading.privacy", titleRes = R.string.settings_privacy_section) {
        SettingsGroup(listOf(Unit, Unit)) { _, position ->
            when (position) {
                com.ruizurraca.healthmanager.core.designsystem.HmGroupPosition.FIRST ->
                    HmCard(shape = position.shape(), tag = "settings.privacy.card") {
                        privacyUrl?.let { url ->
                            HmTextButton(
                                onClick = { onOpenPrivacy(url) },
                                modifier = Modifier.testTag("settings.privacy.open"),
                            ) {
                                Text(stringResource(R.string.settings_privacy_action))
                            }
                        }
                    }
                else ->
                    HmCard(shape = position.shape(), tag = "settings.wipe.card") {
                        Text(
                            text = stringResource(R.string.settings_wipe_action),
                            style = HmType.body,
                            color = MaterialTheme.colorScheme.error,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = HmShape.minTouchTarget)
                                    .clickable(role = Role.Button, onClick = dataActions.openWipe)
                                    .testTag("settings.wipe.open"),
                        )
                    }
            }
        }
    }
}

/** Every callback the Settings screen forwards, so the section builder takes one argument instead of six. */
internal data class SettingsCallbacks(
    val onSyncNow: () -> Unit,
    val onFrequency: (FrequencyChoice) -> Unit,
    val onUnits: (com.ruizurraca.healthmanager.core.model.UnitSystem?) -> Unit,
    val onMoveSource: (com.ruizurraca.healthmanager.core.model.HealthDataType, Int, Int) -> Unit,
    val onOpenPrivacy: (String) -> Unit,
)

/**
 * DESIGN §14.7: one section is a gold eyebrow marked as a heading, followed by a `Column` of **groups**,
 * `groupGap` apart, carrying the tag `settings.card.<tag>`. One item, so the heading and its rows scroll
 * together and cannot interleave with the next section; the single divider card is gone.
 */
internal fun androidx.compose.foundation.lazy.LazyListScope.section(
    tag: String,
    @androidx.annotation.StringRes titleRes: Int,
    content: @Composable ColumnScope.() -> Unit,
) {
    hmSection(key = "section.$tag") {
        Column(modifier = Modifier.fillMaxWidth()) {
            HmEyebrow(
                text = stringResource(titleRes),
                modifier = Modifier.semantics { heading() }.testTag(tag),
            )
            Column(
                modifier = Modifier.fillMaxWidth().testTag("settings.card.$tag"),
                verticalArrangement = Arrangement.spacedBy(HmSpacing.groupGap),
            ) {
                content()
            }
        }
    }
}

/**
 * DESIGN §14.7: the rows of one section are **groups**, not one card. A settings section holds six rows
 * at most, so they compose inside the section's own column instead of becoming lazy items, and the
 * group keeps the tag of the section it belongs to.
 */
@Composable
internal fun <T> SettingsGroup(
    rows: List<T>,
    row: @Composable (T, com.ruizurraca.healthmanager.core.designsystem.HmGroupPosition) -> Unit,
) {
    rows.forEachIndexed { index, item ->
        row(
            item,
            com.ruizurraca.healthmanager.core.designsystem
                .hmGroupPosition(index, rows.size),
        )
    }
}
