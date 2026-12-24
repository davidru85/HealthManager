package com.ruizurraca.healthmanager.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.repository.WipeResult
import com.ruizurraca.healthmanager.core.domain.usecase.DeleteTypeDataUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveRevocationPromptUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSyncOverviewUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RevocationPromptUiState
import com.ruizurraca.healthmanager.core.domain.usecase.UnlinkResult
import com.ruizurraca.healthmanager.core.domain.usecase.UnlinkUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.WipeLocalDataUseCase
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

/**
 * The settings screen's state. Sync is never launched from `init` (a screen visit must not start a
 * network-shaped job); `Sync now` is the only trigger, and it is a single call per accepted click.
 */
@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        observeOverview: ObserveSyncOverviewUseCase,
        private val requestSync: RequestSyncUseCase,
        private val syncRepository: com.ruizurraca.healthmanager.core.domain.repository.SyncRepository,
        private val settingsRepository: com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository,
        private val sourcePriority: com.ruizurraca.healthmanager.core.domain.repository.SourcePriorityRepository,
        private val labels: com.ruizurraca.healthmanager.core.domain.repository.AppLabelRepository,
        private val dataLifecycle: DataLifecycleCollaborators,
        private val healthAccess: com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository,
        clock: Clock,
    ) : ViewModel() {
        private val mapper = SyncRowMapper(clock)
        private val error = MutableStateFlow<SettingsError?>(null)

        /** The dialog and the in-flight claim are one state, so they cannot disagree. */
        private val wipe = MutableStateFlow(WipeUiState())

        /** The claim, separate from the published state so a click never waits for a frame. */
        private val wipeInFlight = MutableStateFlow(false)

        /** The unlink claim, for the same reason as the wipe's: the flow is a frame behind. */
        private val unlinkInFlight = MutableStateFlow(false)

        private val unlinkDialog = MutableStateFlow(false)

        private val revocationInFlight = MutableStateFlow(false)

        private data class WipeUiState(
            val visible: Boolean = false,
            val navigateTo: WipeNavigation? = null,
        )

        /**
         * Claimed synchronously by [syncNow] and released when the run settles. The status flow is
         * asynchronously behind, so checking it alone lets two clicks in the same frame both pass.
         */
        private val inFlight = MutableStateFlow(false)

        /**
         * The stored values, mapped on every emission. The two "enabled" flags are screen policy and
         * stay true here; the route decides them from the permission and background state.
         */
        private val valuesMapper = SettingsValuesMapper()

        /**
         * A frequency choice needs background access to have any effect, and a history choice above
         * 30 days needs the history grant. Both were always enabled, so picking 365 days promised an
         * import the app could not perform.
         */
        private val valuesFlow: Flow<SettingsValues> =
            combine(
                settingsRepository.settings,
                healthAccess.observePermissionState(),
            ) { settings, permission ->
                valuesMapper.map(
                    settings = settings,
                    syncChoicesEnabled = permission.backgroundGranted && permission.backgroundFeatureAvailable,
                    // The 30-day choice is always valid; the longer ones need the grant.
                    historyChoicesEnabled = permission.historyGranted,
                )
            }

        /** The four types with a per-source choice, each observed independently. */
        val sources: StateFlow<Map<HealthDataType, List<SourceRow>>> =
            combine(
                observed(WEIGHT),
                observed(EXERCISE),
                observed(SLEEP),
                observed(HEART_RATE),
            ) { weight, exercise, sleep, heartRate ->
                mapOf(
                    WEIGHT to weight,
                    EXERCISE to exercise,
                    SLEEP to sleep,
                    HEART_RATE to heartRate,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())

        private fun observed(type: HealthDataType): Flow<List<SourceRow>> =
            sourcePriority.observeOrigins(type).map { origins ->
                origins.map { pkg -> SourceRow(packageName = pkg, label = labels.labelFor(pkg)) }
            }

        /** Moves one source; the repository receives the full permutation, once. */
        fun moveSource(
            type: com.ruizurraca.healthmanager.core.model.HealthDataType,
            from: Int,
            to: Int,
        ) {
            val current = sources.value[type] ?: return
            if (from !in current.indices || to !in current.indices) return
            val reordered = current.map { it.packageName }.toMutableList().apply { add(to, removeAt(from)) }
            viewModelScope.launch {
                reportingFailuresAs(SettingsError.SYNC_FAILED) { sourcePriority.reorder(type, reordered) }
            }
        }

        val state: StateFlow<SettingsUiState> =
            combine(
                observeOverview(),
                syncRepository.status,
                error,
                inFlight,
                combine(
                    valuesFlow,
                    wipe,
                    wipeInFlight,
                    combine(unlinkDialog, unlinkInFlight) { visible, claim -> visible to claim },
                    combine(dataLifecycle.observeRevocation(), revocationInFlight) { prompt, claim -> prompt to claim },
                ) { values, wipeState, wipeClaim, unlinkState, revocationState ->
                    Octet(values, wipeState, wipeClaim, unlinkState, revocationState)
                },
            ) { rows, status, currentError, claimed, octet ->
                val currentValues = octet.values
                val wipeState = octet.wipe
                val wipeClaim = octet.wipeClaim
                val (unlinkVisible, unlinkClaim) = octet.unlink
                val (revocation, revocationClaim) = octet.revocation
                SettingsUiState(
                    rows = rows.map(mapper::map),
                    // Disabled while any type runs or a request is already claimed.
                    canSyncNow = status !is SyncStatus.Running && !claimed,
                    error = currentError,
                    values = currentValues,
                    wipeDialogVisible = wipeState.visible,
                    wipeInFlight = wipeClaim,
                    navigateTo = wipeState.navigateTo,
                    unlinkDialogVisible = unlinkVisible,
                    unlinkInFlight = unlinkClaim,
                    revocationTypes =
                        when (revocation) {
                            RevocationPromptUiState.Hidden -> emptyList()
                            is RevocationPromptUiState.Visible -> revocation.types
                            is RevocationPromptUiState.Deleting -> revocation.types
                            is RevocationPromptUiState.Failure -> revocation.types
                        },
                    revocationInFlight = revocationClaim,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = SettingsUiState(),
            )

        fun syncNow() {
            if (syncRepository.status.value is SyncStatus.Running) return
            // `compareAndSet` is the claim: a second click in the same frame loses it and does nothing.
            if (!inFlight.compareAndSet(expect = false, update = true)) return
            viewModelScope.launch {
                try {
                    error.value = null
                    // A failed run keeps the cached rows: the screen says so without hiding them.
                    reportingFailuresAs(SettingsError.SYNC_FAILED) { requestSync(SyncTrigger.MANUAL) }
                } finally {
                    inFlight.value = false
                }
            }
        }

        fun dismissError() {
            error.value = null
        }

        fun openUnlinkDialog() {
            unlinkDialog.value = true
        }

        fun dismissUnlinkDialog() {
            unlinkDialog.value = false
        }

        /** One revoke per accepted click; the claim is synchronous for the same reason as the wipe. */
        fun confirmUnlink() {
            if (!unlinkInFlight.compareAndSet(expect = false, update = true)) return
            viewModelScope.launch {
                try {
                    error.value = null
                    when (dataLifecycle.unlink()) {
                        UnlinkResult.SUCCESS -> unlinkDialog.value = false
                        UnlinkResult.FAILURE -> {
                            error.value = SettingsError.UNLINK_FAILED
                            unlinkDialog.value = false
                        }
                    }
                } finally {
                    unlinkInFlight.value = false
                }
            }
        }

        /**
         * Keeps the cached rows and answers the question for every listed type. It is a per-type
         * acknowledgement, not a global timestamp, so a later revocation can ask again.
         */
        fun keepRevokedData() {
            viewModelScope.launch {
                // The pending set is the source of truth; `state` is one frame behind and would drop
                // a question the user is answering right now.
                val types = settingsRepository.settings.first().pendingRevocationPrompts
                if (types.isEmpty()) return@launch
                reportingFailuresAs(SettingsError.WIPE_FAILED) {
                    types.forEach { settingsRepository.clearPendingRevocationPrompt(it) }
                }
            }
        }

        /** Deletes the listed types and clears only the prompts that actually deleted. */
        fun deleteRevokedData() {
            if (!revocationInFlight.compareAndSet(expect = false, update = true)) return
            viewModelScope.launch {
                try {
                    error.value = null
                    val types = settingsRepository.settings.first().pendingRevocationPrompts
                    if (types.isEmpty()) return@launch
                    reportingFailuresAs(SettingsError.WIPE_FAILED) { dataLifecycle.deleteTypes(types) }
                } finally {
                    revocationInFlight.value = false
                }
            }
        }

        /** One row per emission, carried through the combine without a seventh flow. */
        private data class Octet(
            val values: SettingsValues,
            val wipe: WipeUiState,
            val wipeClaim: Boolean,
            val unlink: Pair<Boolean, Boolean>,
            val revocation: Pair<RevocationPromptUiState, Boolean>,
        )

        fun openWipeDialog() {
            wipe.update { it.copy(visible = true) }
        }

        fun dismissWipeDialog() {
            wipe.update { it.copy(visible = false) }
        }

        /**
         * One wipe per accepted click. The claim is taken synchronously, because the state flow is
         * one frame behind and two taps would otherwise both reach the repository.
         */
        fun confirmWipe() {
            // Same claim as `syncNow`: the flow is a frame behind, so the gate is a synchronous CAS.
            if (!wipeInFlight.compareAndSet(expect = false, update = true)) return
            viewModelScope.launch {
                try {
                    error.value = null
                    when (dataLifecycle.wipe()) {
                        WipeResult.SUCCESS ->
                            wipe.update { it.copy(visible = false, navigateTo = WipeNavigation.ONBOARDING) }

                        WipeResult.FAILURE -> {
                            // The dialog closes and the message stays: a half-finished wipe is not a
                            // state worth reopening a confirmation for.
                            error.value = SettingsError.WIPE_FAILED
                            wipe.update { it.copy(visible = false) }
                        }
                    }
                } finally {
                    wipeInFlight.value = false
                }
            }
        }

        /** One write per accepted choice; the stored value is never changed implicitly. */
        fun setFrequency(choice: FrequencyChoice) {
            viewModelScope.launch {
                // The new value arrives through `valuesFlow`; nothing is copied by hand.
                reportingFailuresAs(SettingsError.SYNC_FAILED) {
                    settingsRepository.setSyncInterval(java.time.Duration.ofMinutes(choice.minutes))
                }
            }
        }

        fun setHistory(choice: HistoryChoice) {
            viewModelScope.launch {
                reportingFailuresAs(SettingsError.SYNC_FAILED) {
                    settingsRepository.setHistoryRange(java.time.Duration.ofDays(choice.days))
                }
            }
        }

        fun setUnits(units: com.ruizurraca.healthmanager.core.model.UnitSystem?) {
            viewModelScope.launch {
                reportingFailuresAs(SettingsError.SYNC_FAILED) { settingsRepository.setUnitsOverride(units) }
            }
        }

        /**
         * Runs [block] and turns a real failure into [shown].
         *
         * Cancellation is control flow, not a failure. `runCatching` catches `CancellationException`
         * too, so every `onFailure { error.value = … }` here reported an action that never happened
         * and left the coroutine running after it had been cancelled (QA-020). One helper instead of
         * six copies of the guard, so a new action cannot reintroduce it by copy-paste.
         */
        private inline fun reportingFailuresAs(
            shown: SettingsError,
            block: () -> Unit,
        ) {
            try {
                block()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (ignored: Throwable) {
                error.value = shown
            }
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L

            /** The four types whose records can come from several apps. */
            val WEIGHT = HealthDataType.WEIGHT
            val EXERCISE = HealthDataType.EXERCISE
            val SLEEP = HealthDataType.SLEEP
            val HEART_RATE = HealthDataType.HEART_RATE
        }
    }
