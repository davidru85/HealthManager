package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.SleepRepository
import com.ruizurraca.healthmanager.core.model.SleepDetail
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * One night's detail by session id. The heartbeat of a night is the night: an id that no longer
 * exists yields null, which the screen renders as the header plus "No records" rather than an error.
 */
class ObserveSleepDetailUseCase(
    private val repository: SleepRepository,
) {
    operator fun invoke(sessionId: String): Flow<SleepDetail?> = repository.observeDetail(sessionId)
}
