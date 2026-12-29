package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypePhase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import java.time.LocalDate

/**
 * Shared card pipeline: today's range drives the data flow, and the type's sync state decorates it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun <D, T> typeCardFlow(
    type: HealthDataType,
    observeToday: ObserveTodayUseCase,
    syncRepository: SyncRepository,
    data: (LocalDate) -> Flow<D>,
    toContent: (LocalDate, D) -> T?,
): Flow<TypeCard<T>> =
    observeToday()
        .flatMapLatest { today ->
            combine(data(today), syncRepository.observeTypeStates()) { days, states ->
                val state = states[type]
                TypeCard(
                    content = toContent(today, days),
                    phase = state?.phase ?: TypePhase.NEVER_SYNCED,
                    importProgress = state?.importProgress,
                    lastSuccessAt = state?.lastSuccessAt,
                    lastError = state?.lastError,
                )
            }
        }.distinctUntilChanged()
