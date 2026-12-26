package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.di.ApplicationScope
import com.ruizurraca.healthmanager.core.data.sync.HistoryWindowPolicy
import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.data.sync.SyncLogger
import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.coveredRange
import com.ruizurraca.healthmanager.core.data.sync.guardedSuspend
import com.ruizurraca.healthmanager.core.domain.DomainConstants
import com.ruizurraca.healthmanager.core.domain.repository.FullHistoryStore
import com.ruizurraca.healthmanager.core.domain.repository.HistoryRepository
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.HealthPermissions
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Opening a list asks for that type's full history (ADR-030). The flag is persisted first, so a run
 * that is interrupted still leaves the type deep; then the existing import path widens the window,
 * because `reopenImportIfWindowWidened` sees a target range longer than the stored one.
 *
 * The work runs in the application scope, not the ViewModel's: leaving the list must not cancel a
 * year of import. `SyncTrigger.MANUAL` on purpose: opening a list is a user action and is not
 * throttled.
 */
@Singleton
class HistoryRepositoryImpl
    @Inject
    constructor(
        private val fullHistory: FullHistoryStore,
        private val windows: HistoryWindowPolicy,
        private val store: SyncStateStore,
        private val coordinator: SyncCoordinator,
        private val dataSource: HealthConnectDataSource,
        @param:ApplicationScope private val scope: CoroutineScope,
        private val logger: SyncLogger,
    ) : HistoryRepository {
        override fun requestFullHistory(type: HealthDataType) {
            request(type)
        }

        /** The job is returned only so a test can wait for it. */
        internal fun request(type: HealthDataType): Job =
            scope.launch {
                guardedSuspend(logger, "history") {
                    fullHistory.addFullHistoryType(type)
                    // Three attempts: the first may only join a run that had already passed this type,
                    // the second may only finish an interrupted 30-day import (a window is widened
                    // only after its import completes), and the third widens it.
                    repeat(ATTEMPTS) {
                        if (!isPending(type)) return@guardedSuspend
                        coordinator.sync(SyncTrigger.MANUAL)
                    }
                }
            }

        private suspend fun isPending(type: HealthDataType): Boolean {
            val granted = dataSource.grantedPermissions()
            val readable = granted.containsAll(HealthPermissions.required(type))
            val state = store.get(type)
            val covered = state?.coveredRange()
            val target = windows.rangeFor(type)
            val effective =
                if (HealthPermissions.HISTORY in granted) target else minOf(target, DomainConstants.NO_HISTORY_WINDOW)
            return when {
                !readable -> false
                // Never imported: the run this request joins still owes it every block.
                state?.initialSyncCompletedAtEpochMs == null -> true
                covered == null -> false
                else -> covered < effective
            }
        }

        private companion object {
            const val ATTEMPTS = 3
        }
    }
