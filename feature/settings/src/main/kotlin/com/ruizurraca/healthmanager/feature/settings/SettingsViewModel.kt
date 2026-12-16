package com.ruizurraca.healthmanager.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSyncOverviewUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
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
        clock: Clock,
    ) : ViewModel() {
        private val mapper = SyncRowMapper(clock)
        private val error = MutableStateFlow<SettingsError?>(null)

        /**
         * Claimed synchronously by [syncNow] and released when the run settles. The status flow is
         * asynchronously behind, so checking it alone lets two clicks in the same frame both pass.
         */
        private val inFlight = MutableStateFlow(false)

        val state: StateFlow<SettingsUiState> =
            combine(
                observeOverview(),
                syncRepository.status,
                error,
                inFlight,
            ) { rows, status, currentError, claimed ->
                SettingsUiState(
                    rows = rows.map(mapper::map),
                    // Disabled while any type runs or a request is already claimed.
                    canSyncNow = status !is SyncStatus.Running && !claimed,
                    error = currentError,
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
                    runCatching { requestSync(SyncTrigger.MANUAL) }
                        // A failed run keeps the cached rows: the screen says so without hiding them.
                        .onFailure { error.value = SettingsError.SYNC_FAILED }
                } finally {
                    inFlight.value = false
                }
            }
        }

        fun dismissError() {
            error.value = null
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
