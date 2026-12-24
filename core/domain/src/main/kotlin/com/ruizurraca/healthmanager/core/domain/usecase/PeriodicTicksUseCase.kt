package com.ruizurraca.healthmanager.core.domain.usecase

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Duration

/**
 * Emits once per [interval] while someone is collecting. It exists so the freshness line can age
 * without an upstream emission: between two syncs nothing changes, so a dashboard left open said
 * "Updated just now" forever and never crossed the 24-hour boundary (QA-018).
 *
 * It is deliberately clock-free — a `delay` is virtual time in tests and real time in the app, and a
 * domain use case that read `Clock` would have to be advanced by hand to make a tick happen.
 */
class PeriodicTicksUseCase(
    private val interval: Duration = DEFAULT_INTERVAL,
) {
    operator fun invoke(): Flow<Unit> =
        flow {
            while (true) {
                delay(interval.toMillis())
                emit(Unit)
            }
        }

    companion object {
        /**
         * A minute is the smallest step the rendered copy shows (`AgeBucket.JustNow` ends there);
         * anything finer would recompose the header without changing a character.
         */
        val DEFAULT_INTERVAL: Duration = Duration.ofMinutes(1)
    }
}
