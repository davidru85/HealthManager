package com.ruizurraca.healthmanager.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.DATA_TYPE_ORDER
import com.ruizurraca.healthmanager.core.model.HealthPermissionRequest
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The dashboard's "grant access" button.
 *
 * The system dialog is owned by the route (an Activity result contract cannot live in a ViewModel),
 * so this class only decides **what** to ask for and what to do with the answer: refresh the cached
 * snapshot and start the sync the new grant makes possible. Every card's grant button and the
 * "turn on background reads" banner share this one request.
 */
@HiltViewModel
class PermissionViewModel
    @Inject
    constructor(
        private val healthAccess: HealthAccessRepository,
        private val requestSync: RequestSyncUseCase,
    ) : ViewModel() {
        /**
         * The read permissions of the data types only. Background and history are optional and have
         * their own entry points; once either is permanently declined the system closes the whole
         * request without showing it, so bundling them would leave the card's button doing nothing.
         */
        fun allPermissions(): Set<String> =
            healthAccess.permissionsToRequest(
                HealthPermissionRequest(
                    types = DATA_TYPE_ORDER.toSet(),
                    includeBackground = false,
                    includeHistory = false,
                ),
            )

        /** The degraded-mode banner asks for background reads alone, never bundled with data types. */
        fun backgroundPermissions(): Set<String> =
            healthAccess.permissionsToRequest(
                HealthPermissionRequest(types = emptySet(), includeBackground = true),
            )

        /** History access alone, asked for by the "Load more" button of a list (ADR-032). */
        fun historyPermissions(): Set<String> =
            healthAccess.permissionsToRequest(HealthPermissionRequest(types = emptySet(), includeHistory = true))

        /**
         * After the system dialog, or after the user came back from Health Connect's settings (where
         * the dialog sends them once it stops asking). The sync is what actually fills the cards.
         */
        fun onResult() {
            viewModelScope.launch {
                runCatching {
                    healthAccess.refreshPermissionState()
                    requestSync(SyncTrigger.PERMISSIONS_GRANTED)
                }.onFailure { if (it is CancellationException) throw it }
            }
        }
    }
