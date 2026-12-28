package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SkipReason
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.SyncReport
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.core.model.TypeSyncResult
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock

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
    private val clock: Clock,
    /**
     * Records that a type is missing its permission. The cards read this from Room; skipping the
     * type in silence left a revoked type looking healthy and a never-granted one loading forever.
     */
    private val onPermissionSkipped: suspend (HealthDataType) -> Unit = {},
    /** Clears the flag once the permission is present again, before the syncer runs. */
    private val onPermissionPresent: suspend (HealthDataType) -> Unit = {},
    /** A class-only log line for a read-only pass failure; null means silent. */
    private val logger: ((String) -> Unit)? = null,
) {
    val registeredTypes: Set<HealthDataType> get() = syncers.map { it.type }.toSet()

    /**
     * Runs every registered type and aggregates the canonical `SyncReport` (P2-01): one
     * `TypeSyncResult` per type, keyed by type. The UI reads that map; it is not a second model.
     */
    suspend fun syncAll(trigger: String): SyncReport =
        mutex.withLock {
            val startedAt = clock.instant()
            val results = linkedMapOf<HealthDataType, TypeSyncResult>()
            val skippedReason = if (!availability()) SkipReason.UNAVAILABLE else null
            if (skippedReason != null) {
                // An unavailable SDK skips every type; the map is still filled so the UI can say
                // which ones are waiting rather than showing an empty report.
                order.mapNotNull { type -> syncers.firstOrNull { it.type == type } }.forEach { syncer ->
                    results[syncer.type] = TypeSyncResult.Skipped(skippedReason)
                }
                return@withLock SyncReport(trigger.toTrigger(), startedAt, clock.instant(), results)
            }

            val granted = permissions()
            order.mapNotNull { type -> syncers.firstOrNull { it.type == type } }.forEach { syncer ->
                if (!granted.containsAll(syncer.requiredPermissions)) {
                    onPermissionSkipped(syncer.type)
                    results[syncer.type] = TypeSyncResult.Skipped(SkipReason.PERMISSION_MISSING)
                    return@forEach
                }
                // A grant that came back must clear the flag before the run touches `sync_state`.
                onPermissionPresent(syncer.type)
                // One type failing must not stop the rest: "sequential per type" is not "stop at the
                // first failure", and a broken calories syncer should not cost the user their steps.
                try {
                    // The syncer's own counts are the report's results: they are what it wrote,
                    // deleted and recomputed, not a guess made up by the engine.
                    results[syncer.type] = syncer.sync(trigger)
                } catch (cancellation: kotlinx.coroutines.CancellationException) {
                    throw cancellation
                } catch (error: SyncRunFailure) {
                    // The classified failure the syncers raise; anything else is a defect and must
                    // not be silently turned into "this type failed".
                    results[syncer.type] = TypeSyncResult.Failed(error.failure)
                } catch (expired: TokenExpiredException) {
                    // Every syncer recovers its own expiry; this is the safety net for a new one that
                    // forgets, so one dead type cannot abort the whole run. The cause stays attached
                    // to the failure, so it is visible once and not silently dropped.
                    results[syncer.type] =
                        TypeSyncResult.Failed(
                            SyncFailure.Unexpected(expired::class.java.simpleName).also {
                                expired.addSuppressed(expired)
                            },
                        )
                }
            }
            SyncReport(trigger.toTrigger(), startedAt, clock.instant(), results)
        }

    /**
     * The engine receives a label; the report carries the parsed trigger. An unknown label is a
     * manual run: the label is for logs, and inventing a fourth trigger would be worse.
     */
    private fun String.toTrigger(): SyncTrigger =
        SyncTrigger.entries.firstOrNull { it.name.equals(this, ignoreCase = true) } ?: SyncTrigger.MANUAL

    /**
     * Calls [TypeSyncer.readWindow] on every permitted syncer accepted by [include] and returns the
     * types that succeeded. Same lock, availability and permission gating as [syncAll], in the same
     * order. A type without its permission is skipped **silently**: `syncAll` in the same run records
     * the permission state, and a read-only pass is not a sync.
     *
     * Never marks success or failure: the caller (the runner) does neither either.
     */
    suspend fun readWindow(
        window: com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow,
        include: suspend (HealthDataType) -> Boolean,
    ): Set<HealthDataType> =
        mutex.withLock {
            if (!availability()) return@withLock emptySet()
            val granted = permissions()
            val succeeded = linkedSetOf<HealthDataType>()
            order.mapNotNull { type -> syncers.firstOrNull { it.type == type } }.forEach { syncer ->
                if (!granted.containsAll(syncer.requiredPermissions)) return@forEach
                if (!include(syncer.type)) return@forEach
                runCatching { syncer.readWindow(window) }
                    .onSuccess { succeeded += syncer.type }
                    .onFailure { error ->
                        // Cancellation is structural, not a failure of the type.
                        if (error is kotlinx.coroutines.CancellationException) throw error
                        // ADR-031: the pass never fails a type; the reason is the class only.
                        logger?.invoke("${syncer.type}: ${error::class.simpleName}")
                    }
            }
            succeeded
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
