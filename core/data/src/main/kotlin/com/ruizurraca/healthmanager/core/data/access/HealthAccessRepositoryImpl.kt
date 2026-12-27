package com.ruizurraca.healthmanager.core.data.access

import com.ruizurraca.healthmanager.core.data.mapping.toDomain
import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.healthconnect.HcAvailability
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.HealthPermissions
import com.ruizurraca.healthmanager.core.model.HealthAvailability
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HealthPermissionRequest
import com.ruizurraca.healthmanager.core.model.PermissionState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Caches the permission snapshot so navigation never sees a fabricated all-false state, and keeps a
 * revocation prompt pending only for a type that had been granted before.
 */
@Singleton
class HealthAccessRepositoryImpl
    @Inject
    constructor(
        private val dataSource: HealthConnectDataSource,
        private val settings: com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository,
    ) : HealthAccessRepository {
        private val snapshot = MutableStateFlow<PermissionState?>(null)

        /** The platform keeps reporting revoked grants until the process dies. */
        @Volatile
        private var unlinked = false

        override val isUnlinked: Boolean get() = unlinked

        /**
         * Types that lost a **required** permission, kept in the repository that survives a restart.
         * A lost optional permission never reaches here: `READ_ACTIVE_CALORIES_BURNED` and
         * `READ_RESTING_HEART_RATE` are not a retention question, and clearing their cached values
         * for a missing optional grant would delete data the type still owns (SC-48).
         */
        val revokedTypes: MutableStateFlow<Set<HealthDataType>> = MutableStateFlow(emptySet())

        override suspend fun availability(): HealthAvailability = dataSource.availability().toDomain()

        /**
         * Seeds itself: a returning user who never opens onboarding would otherwise see no emission
         * at all, so the periodic worker and the expiry reminder were never scheduled after a cold
         * start and a revocation was never noticed.
         */
        override fun observePermissionState(): Flow<PermissionState> =
            flow {
                // A throwing probe must not kill the collector: the background controller collects
                // this flow, and a dead collector stops scheduling the periodic sync.
                runCatching { refreshPermissionState() }
                    .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
                emitAll(snapshot.filterNotNull())
            }

        override suspend fun permissionState(): PermissionState {
            snapshot.value?.let { return it }
            refreshPermissionState()
            return snapshot.value ?: EMPTY_STATE
        }

        override suspend fun refreshPermissionState() {
            val previous = snapshot.value
            // An unavailable provider answers `getGrantedPermissions` with nothing, which is not a
            // revocation: treating it as one offered to delete every type's data during an outage.
            // The cached snapshot stands until the service can be asked.
            val available = dataSource.availability() == HcAvailability.AVAILABLE
            if (!available) {
                if (snapshot.value == null) {
                    // A first launch with no provider has nothing cached and nothing granted.
                    snapshot.value = EMPTY_STATE
                }
                return
            }
            val granted = if (unlinked) emptySet() else dataSource.grantedPermissions()
            val state =
                PermissionState(
                    grantedTypes =
                        HealthDataType.entries.filterTo(mutableSetOf()) { type ->
                            HealthPermissions.required(type).all { it in granted }
                        },
                    backgroundGranted = HealthPermissions.BACKGROUND in granted,
                    historyGranted = HealthPermissions.HISTORY in granted,
                    backgroundFeatureAvailable = dataSource.isBackgroundReadAvailable(),
                    historyFeatureAvailable = dataSource.isHistoryReadAvailable(),
                )
            // The in-memory snapshot is null after a restart; the persisted set is what makes a
            // revocation made while the app was dead visible on the next launch.
            val previousGranted = previous?.grantedTypes ?: settings.lastGrantedTypes()
            val newlyRevoked = previousGranted - state.grantedTypes
            // Persisted, not just held: a revocation noticed before a process death must still be
            // answered afterwards. `addPendingRevocationPrompt` is idempotent, so repeated refreshes
            // do not duplicate the question.
            newlyRevoked.forEach { settings.addPendingRevocationPrompt(it) }
            // A type that is granted again has no retention question left to answer.
            state.grantedTypes.forEach { settings.clearPendingRevocationPrompt(it) }
            revokedTypes.value = revokedTypes.value + newlyRevoked
            settings.setLastGrantedTypes(state.grantedTypes)
            snapshot.value = state
        }

        override fun permissionsToRequest(request: HealthPermissionRequest): Set<String> {
            unlinked = false
            return HealthPermissions.forRequest(request)
        }

        override suspend fun revokeAllPermissions() {
            dataSource.revokeAllPermissions()
            unlinked = true
            // The in-app dialog already answered the retention question, also for the next launch.
            settings.setLastGrantedTypes(emptySet())
            snapshot.value = null
            revokedTypes.value = emptySet()
        }

        private companion object {
            val EMPTY_STATE =
                PermissionState(
                    grantedTypes = emptySet(),
                    backgroundGranted = false,
                    historyGranted = false,
                    backgroundFeatureAvailable = false,
                    historyFeatureAvailable = false,
                )
        }
    }
