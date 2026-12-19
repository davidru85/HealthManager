package com.ruizurraca.healthmanager.sync

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.ruizurraca.healthmanager.core.data.sync.ForegroundSyncObserver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Wires `ProcessLifecycleOwner` to the observer. Registered once, from `:app`: features must not
 * start a sync, and a ViewModel `init` must not either (AGENTS.md).
 */
@Singleton
class ForegroundSyncRegistration
    @Inject
    constructor(
        private val observer: ForegroundSyncObserver,
        private val healthAccess: com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository,
        @param:com.ruizurraca.healthmanager.core.data.di.ApplicationScope private val scope: CoroutineScope,
        private val logger: com.ruizurraca.healthmanager.core.data.sync.SyncLogger,
    ) {
        fun register() {
            ProcessLifecycleOwner.get().lifecycle.addObserver(
                object : DefaultLifecycleObserver {
                    override fun onStart(owner: LifecycleOwner) {
                        scope.launch {
                            // Guarded: every foreground entry after a failed sync would otherwise crash.
                            com.ruizurraca.healthmanager.core.data.sync.guardedSuspend(logger, "foreground") {
                                // A permission changed while the app was backgrounded is otherwise only
                                // noticed at the next onboarding visit or unlink.
                                healthAccess.refreshPermissionState()
                                observer.onForeground()
                            }
                        }
                    }
                },
            )
        }
    }
