package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** What one full run did, for logging and for the UI's non-blocking banner. */
data class SyncReport(
    val ran: List<HealthDataType>,
    val skippedForPermission: List<HealthDataType>,
    val skippedUnavailable: Boolean,
)

/**
 * Runs every registered syncer in the canonical order, one at a time, behind a process-wide lock so
 * concurrent triggers join the in-flight run instead of starting a second one.
 */
class SyncEngine(
    private val syncers: List<TypeSyncer>,
    private val permissions: suspend () -> Set<String>,
    private val availability: suspend () -> Boolean,
    val order: List<HealthDataType> = SYNC_ORDER,
    private val mutex: Mutex = Mutex(),
) {
    val registeredTypes: Set<HealthDataType> get() = syncers.map { it.type }.toSet()

    suspend fun syncAll(trigger: String): SyncReport =
        mutex.withLock {
            if (!availability()) return@withLock SyncReport(emptyList(), emptyList(), skippedUnavailable = true)

            val granted = permissions()
            val ran = mutableListOf<HealthDataType>()
            val skipped = mutableListOf<HealthDataType>()
            order.mapNotNull { type -> syncers.firstOrNull { it.type == type } }.forEach { syncer ->
                if (granted.containsAll(syncer.requiredPermissions)) {
                    syncer.sync(trigger)
                    ran += syncer.type
                } else {
                    skipped += syncer.type
                }
            }
            SyncReport(ran, skipped, skippedUnavailable = false)
        }

    /** Recomputes one type's local days only; exactly one syncer must own it. */
    suspend fun recompute(type: HealthDataType) {
        val syncer =
            syncers.singleOrNull { it.type == type }
                ?: throw IllegalArgumentException("No single syncer registered for $type")
        syncer.sync("recompute")
    }
}
