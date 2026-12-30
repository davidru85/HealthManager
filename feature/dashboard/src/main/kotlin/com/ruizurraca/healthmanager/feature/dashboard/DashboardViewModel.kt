package com.ruizurraca.healthmanager.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.FreshnessEvaluator
import com.ruizurraca.healthmanager.core.domain.usecase.DashboardState
import com.ruizurraca.healthmanager.core.domain.usecase.QuietRefreshPolicy
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.HealthPermissionRequest
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import java.time.Clock

/**
 * The header's ViewModel. It never starts a sync from `init` (AGENTS.md): the process-level trigger
 * owns that. It only maps upstream state and forwards explicit user actions.
 *
 * `ShowError` is emitted on a **transition** into Failed, or when the reason changes — not on every
 * emission, or a snackbar would reappear on each recomposition of unchanged state.
 *
 * [ticks] re-evaluates the age without waiting for an upstream emission: nothing emits between two
 * syncs, so a screen left open kept claiming "Updated just now" past the 24-hour boundary (QA-018).
 * The interval is the granularity the rendered copy needs — `AgeBucket` changes at the minute — and
 * the ticker only recomputes freshness, never requests a sync.
 */
@dagger.hilt.android.lifecycle.HiltViewModel
class DashboardViewModel
    @javax.inject.Inject
    constructor(
        private val upstream: Flow<DashboardState>,
        private val requestSync: RequestSyncUseCase,
        private val clock: Clock,
        ticks: Flow<Unit> = emptyFlow(),
    ) : ViewModel() {
        private val freshnessEvaluator = FreshnessEvaluator(clock)

        private val _uiState = MutableStateFlow(DashboardUiState.initial)
        val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

        private val _events = MutableSharedFlow<DashboardEvent>(extraBufferCapacity = 1)
        val events: SharedFlow<DashboardEvent> = _events.asSharedFlow()

        private var lastFailure: SyncFailure? = null

        /**
         * The failure a transient message is showing, or null. It is state rather than only a flow
         * emission because a `SharedFlow` with no subscriber drops the value: the route subscribes after
         * the first composition, so the very first failure was lost. The route clears it once shown.
         */
        private val _snackbar = MutableStateFlow<DashboardBannerMessage?>(null)
        val snackbar: StateFlow<DashboardBannerMessage?> = _snackbar.asStateFlow()

        /** The last upstream state, kept so a tick can re-evaluate the age without a new emission. */
        private var lastState: DashboardState? = null

        init {
            viewModelScope.launch {
                upstream.collect { state ->
                    lastState = state
                    onState(state)
                }
            }
            viewModelScope.launch {
                ticks.collect {
                    // Only the age moves: the sync status, banners and pending set are unchanged, so
                    // re-running the mapper would rebuild an identical list.
                    lastState?.let { state ->
                        // P17-01: the seven-day boundary is elapsed time too, so the running visual
                        // is re-decided with the age; the sync status itself never changes here.
                        _uiState.value =
                            _uiState.value.copy(
                                freshness = freshnessEvaluator.evaluate(state.lastSuccessAt),
                                isRefreshing = QuietRefreshPolicy.showRunning(state.syncStatus, state.cache, clock),
                            )
                    }
                }
            }
        }

        private fun onState(state: DashboardState) {
            val freshness = freshnessEvaluator.evaluate(state.lastSuccessAt)
            _uiState.value =
                DashboardUiState(
                    freshness = freshness,
                    // P17-01: a recent Room cache hides every running visual; the status itself is
                    // untouched, so a failure or a completion still reaches its own consumer.
                    isRefreshing = QuietRefreshPolicy.showRunning(state.syncStatus, state.cache, clock),
                    banners = DashboardBannerMapper.map(state.syncStatus, freshness),
                    degradedMode = state.degradedMode,
                )
            val failure = (state.syncStatus as? SyncStatus.Failed)?.reason
            if (failure != null && failure != lastFailure) {
                _snackbar.value = DashboardBannerMapper.errorMessage(failure)
            }
            lastFailure = failure
        }

        /** Called once the message has been shown, so a recomposition does not show it again. */
        fun onSnackbarShown() {
            _snackbar.value = null
        }

        fun onRefresh() {
            viewModelScope.launch {
                // The coordinator publishes SyncStatus.Failed before it throws, so the banner reports
                // the reason; letting it escape here would kill the process instead.
                runCatching { requestSync(SyncTrigger.MANUAL) }
                    .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
            }
        }

        fun onBannerAction(action: BannerAction) {
            when (action) {
                BannerAction.RETRY -> onRefresh()
                BannerAction.TURN_ON_BACKGROUND ->
                    _events.tryEmit(
                        DashboardEvent.RequestPermissions(
                            HealthPermissionRequest(
                                types = emptySet(),
                                includeBackground = true,
                                includeOptional = false,
                            ),
                        ),
                    )
            }
        }
    }
