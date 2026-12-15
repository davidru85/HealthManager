package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** What one full run did, for logging and for the UI's non-blocking banner. */
data class SyncReport(
    val ran: List<HealthDataType>,
    val skippedForPermission: List<HealthDataType>,
    val skippedUnavailable: Boolean,
    /** Types whose own run failed. The rest still ran: one failure does not abort the others. */
    val failed: List<HealthDataType> = emptyList(),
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
            val failures = mutableListOf<HealthDataType>()
            order.mapNotNull { type -> syncers.firstOrNull { it.type == type } }.forEach { syncer ->
                if (!granted.containsAll(syncer.requiredPermissions)) {
                    skipped += syncer.type
                    return@forEach
                }
                // One type failing must not stop the rest: "sequential per type" is not "stop at the
                // first failure", and a broken calories syncer should not cost the user their steps.
                val failure =
                    try {
                        syncer.sync(trigger)
                        null
                    } catch (cancellation: kotlinx.coroutines.CancellationException) {
                        throw cancellation
                    } catch (error: SyncRunFailure) {
                        // The classified failure the syncers raise; anything else is a defect and must
                        // not be silently turned into "this type failed".
                        error
                    }
                if (failure == null) {
                    ran += syncer.type
                } else {
                    failures += syncer.type
                }
            }
            SyncReport(ran, skipped, skippedUnavailable = false, failed = failures)
        }

    /** Recomputes one type's local days only; exactly one syncer must own it. */
    suspend fun recompute(type: HealthDataType) =
        // Under the same lock as syncAll: a recompute running beside a full sync would double-drain
        // the same dirty days and interleave their clearing.
        mutex.withLock {
            val syncer =
                syncers.singleOrNull { it.type == type }
                    ?: throw IllegalArgumentException("No single syncer registered for $type")
            syncer.sync("recompute")
        }
}
