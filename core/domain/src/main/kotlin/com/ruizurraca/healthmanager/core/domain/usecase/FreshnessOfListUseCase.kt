package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.Freshness
import com.ruizurraca.healthmanager.core.domain.FreshnessEvaluator
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import java.time.Clock

/**
 * One list's freshness line (P16-24): the same words and the same 24-hour warning the dashboard
 * uses, but from **this** type's last success, so a type 48 hours behind is not hidden by another one
 * synced now. The tick recomputes the age while the list stays open.
 */
class FreshnessOfListUseCase(
    private val syncRepository: com.ruizurraca.healthmanager.core.domain.repository.SyncRepository,
    private val clock: Clock,
    /** The one-minute tick every list and the dashboard share; injected so no list starts a timer. */
    private val ticks: Flow<Unit>,
) {
    operator fun invoke(type: HealthDataType): Flow<Freshness?> =
        combine(syncRepository.observeTypeStates(), ticks.onStart { emit(Unit) }) { states, _ ->
            FreshnessEvaluator(clock).evaluate(states[type]?.lastSuccessAt)
        }
}
