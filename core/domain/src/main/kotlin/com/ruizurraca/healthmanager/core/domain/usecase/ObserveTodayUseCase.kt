package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.millisUntilNextLocalMidnight
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

/** Emits today's date and again whenever the local date changes. */
class ObserveTodayUseCase(
    private val clock: Clock,
    private val deviceZone: () -> ZoneId,
) {
    operator fun invoke(): Flow<LocalDate> =
        flow {
            var last: LocalDate? = null
            while (true) {
                val today = clock.instant().atZone(deviceZone()).toLocalDate()
                if (today != last) {
                    emit(today)
                    last = today
                }
                delay(millisUntilNextLocalMidnight(clock.instant(), deviceZone()))
            }
        }
}
