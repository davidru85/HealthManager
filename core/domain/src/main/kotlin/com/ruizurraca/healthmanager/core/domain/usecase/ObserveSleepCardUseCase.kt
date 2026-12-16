package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.SleepRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SleepDay
import java.time.Duration
import java.time.LocalDate

/**
 * The sleep card's data: the night that ended today (`SleepDay.night`) and today's naps, which are
 * separate facts. A day with neither is content-null, not a zero-length night.
 */
class ObserveSleepCardUseCase(
    private val observeToday: ObserveTodayUseCase,
    private val syncRepository: SyncRepository,
    private val sleepRepository: SleepRepository,
) {
    operator fun invoke() =
        typeCardFlow(
            type = HealthDataType.SLEEP,
            observeToday = observeToday,
            syncRepository = syncRepository,
            data = { today -> sleepRepository.observeDays(today..today) },
            toContent = { today, days -> toSummary(today, days) },
        )

    private fun toSummary(
        today: LocalDate,
        days: List<SleepDay>,
    ): SleepSummary? {
        val day = days.firstOrNull { it.date == today }
        return day
            ?.takeIf { it.night != null || it.naps.isNotEmpty() }
            ?.let {
                SleepSummary(
                    lastNight = it.night,
                    napsToday =
                        it.naps.map { session ->
                            SleepSessionDuration(Duration.between(session.start, session.end))
                        },
                )
            }
    }
}
