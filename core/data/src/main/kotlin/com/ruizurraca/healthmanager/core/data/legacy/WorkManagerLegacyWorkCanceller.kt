package com.ruizurraca.healthmanager.core.data.legacy

import androidx.work.WorkManager
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Cancels `HealthManagerPeriodicSync` then `HealthManagerImmediateSync`, **sequentially and awaited**.
 * A fire-and-forget cancel would let the v2 schedule start while the v1 chain can still run, which is
 * exactly the duplicate-sync problem the cleanup exists to prevent.
 */
class WorkManagerLegacyWorkCanceller
    @Inject
    constructor(
        private val workManager: WorkManager,
        private val executor: java.util.concurrent.Executor = java.util.concurrent.Executor { it.run() },
    ) : LegacyWorkCanceller {
        override suspend fun cancelLegacyWork() {
            // Sequentially, each awaited before the next: a fire-and-forget cancel would let the v2
            // schedule start while the v1 chain can still fire.
            cancelAndAwait(PERIODIC)
            cancelAndAwait(IMMEDIATE)
        }

        private suspend fun cancelAndAwait(name: String) =
            suspendCancellableCoroutine { continuation ->
                workManager.cancelUniqueWork(name).result.addListener(
                    {
                        if (continuation.isActive) continuation.resume(Unit)
                    },
                    executor,
                )
            }

        companion object {
            const val PERIODIC: String = "HealthManagerPeriodicSync"
            const val IMMEDIATE: String = "HealthManagerImmediateSync"
        }
    }
