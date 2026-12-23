package com.ruizurraca.healthmanager.sync

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.ruizurraca.healthmanager.core.data.sync.ForegroundSyncObserver
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.core.model.TypePhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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
        private val settings: SettingsRepository,
        private val syncRepository: SyncRepository,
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
                                // Nothing is read before onboarding completes, nor after a wipe.
                                if (settings.settings.first().onboardingCompleted) {
                                    observer.onForeground(foregroundTrigger())
                                }
                            }
                        }
                    }
                },
            )
            // The permission dialogs only pause the activity, so no `onStart` follows a grant.
            scope.launch {
                com.ruizurraca.healthmanager.core.data.sync.guardedSuspend(logger, "onboarding") {
                    settings.settings
                        .map { it.onboardingCompleted }
                        .distinctUntilChanged()
                        .drop(1)
                        .filter { it }
                        .collect {
                            healthAccess.refreshPermissionState()
                            observer.onForeground(SyncTrigger.PERMISSIONS_GRANTED)
                        }
                }
            }
        }

        /** The throttle must not hide a grant or a revocation that the stored states do not show yet. */
        private suspend fun foregroundTrigger(): SyncTrigger {
            val granted = healthAccess.permissionState().grantedTypes
            val states = syncRepository.observeTypeStates().first()
            val stale =
                HealthDataType.entries.any { type ->
                    val missing = states[type]?.phase == TypePhase.PERMISSION_MISSING
                    val neverRead = states[type] == null
                    if (type in granted) missing || neverRead else !missing && !neverRead
                }
            return if (stale) SyncTrigger.PERMISSIONS_GRANTED else SyncTrigger.FOREGROUND
        }
    }
