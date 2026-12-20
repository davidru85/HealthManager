package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.HeartRateRepository
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import com.ruizurraca.healthmanager.core.model.HeartRateRange
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.ZoneId

/** One day's stored summary and its range; [range] is null when the day has no reading at all. */
data class HeartRateDay(
    val date: LocalDate,
    val summary: HeartRateDaily?,
    val range: HeartRateRange?,
)

/**
 * One heart-rate day. The range covers the whole local day — `00:00` to the next local midnight — so
 * a 23- or 25-hour DST day is still one day, and the chart comes from P11-15's contract instead of a
 * second query. There is no phase here: the list owns that, and a day detail has no type-level state.
 */
class ObserveHeartRateDayUseCase(
    private val heartRate: HeartRateRepository,
    private val deviceZone: () -> ZoneId,
) {
    operator fun invoke(date: LocalDate): Flow<HeartRateDay> =
        combine(
            heartRate.observeDaily(date..date),
            heartRate.observeRange(dayStart(date), dayEnd(date)),
        ) { days, range ->
            HeartRateDay(date = date, summary = days.firstOrNull(), range = range)
        }

    /** `00:00` local in the device zone: the zone's own rules make a DST day 23 or 25 hours long. */
    fun dayStart(date: LocalDate): java.time.Instant = date.atStartOfDay(deviceZone()).toInstant()

    fun dayEnd(date: LocalDate): java.time.Instant = date.plusDays(1).atStartOfDay(deviceZone()).toInstant()
}
