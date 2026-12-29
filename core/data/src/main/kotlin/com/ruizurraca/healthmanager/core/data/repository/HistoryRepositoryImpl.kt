package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.di.ApplicationScope
import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.data.sync.SyncLogger
import com.ruizurraca.healthmanager.core.data.sync.guardedSuspend
import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.domain.repository.HistoryDepthStore
import com.ruizurraca.healthmanager.core.domain.repository.HistoryRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HistoryDepth
import com.ruizurraca.healthmanager.core.model.LoadOlderState
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * "Load more" from the end of a list (ADR-032).
 *
 * [loadOlder] raises the requested depth for one type and asks the coordinator for a run; the run's
 * existing import path widens the window, because `reopenImportIfWindowWidened` sees a target range
 * longer than the stored one. The work runs in the application scope, never the ViewModel's: leaving
 * the list must not cancel a year of import.
 *
 * `loaded` moves only in [HistorySettle], which the runner calls after `syncAll`, so a failed attempt
 * keeps the rows the list already had and the button returns.
 */
@Singleton
class HistoryRepositoryImpl
    @Inject
    constructor(
        private val depths: HistoryDepthStore,
        private val settle: HistorySettle,
        private val coordinator: SyncCoordinator,
        private val healthAccess: HealthAccessRepository,
        @param:ApplicationScope private val scope: CoroutineScope,
        private val logger: SyncLogger,
    ) : HistoryRepository {
        private val loading = MutableStateFlow<Set<HealthDataType>>(emptySet())

        override fun observeLoadOlder(type: HealthDataType): Flow<LoadOlderState> =
            combine(
                depths.observe(type),
                depths.observeAccessDeclined(),
                healthAccess.observePermissionState(),
                loading,
            ) { state, declined, permission, inFlight ->
                when {
                    !permission.historyFeatureAvailable -> LoadOlderState.HIDDEN
                    type in inFlight -> LoadOlderState.LOADING
                    state.loaded == HistoryDepth.ONE_YEAR -> LoadOlderState.HIDDEN
                    !permission.historyGranted && declined -> LoadOlderState.HIDDEN
                    !permission.historyGranted -> LoadOlderState.NEEDS_ACCESS
                    else -> LoadOlderState.AVAILABLE
                }
            }

        override fun loadOlder(type: HealthDataType) {
            val before = loading.getAndUpdate { it + type }
            if (type in before) return
            scope.launch {
                guardedSuspend(logger, "history") { load(type) }
                loading.update { it - type }
            }
        }

        override fun onAccessResult(type: HealthDataType) {
            scope.launch {
                guardedSuspend(logger, "history") {
                    healthAccess.refreshPermissionState()
                    if (healthAccess.observePermissionState().first().historyGranted) {
                        load(type)
                    } else {
                        depths.setAccessDeclined()
                    }
                }
            }
        }

        private suspend fun load(type: HealthDataType) {
            val state = depths.get(type)
            val target =
                if (state.requested == state.loaded) state.loaded.next() else state.requested
            // Null only when the year is already loaded, and the footer hides itself in that case.
            if (target != null) {
                depths.setRequested(type, target)
                // Three attempts: the first may only join a run that had already passed this type, the
                // second may only finish an interrupted import, and the third widens the window.
                repeat(ATTEMPTS) {
                    if (!settle.settle(type)) {
                        coordinator.sync(SyncTrigger.MANUAL)
                    }
                }
            }
        }

        private companion object {
            const val ATTEMPTS = 3
        }
    }
