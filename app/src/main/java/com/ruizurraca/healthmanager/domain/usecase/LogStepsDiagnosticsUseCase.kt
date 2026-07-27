package com.ruizurraca.healthmanager.domain.usecase

import com.ruizurraca.healthmanager.domain.analytics.AggregationWindows
import com.ruizurraca.healthmanager.domain.analytics.StepsSourceDiagnostics
import com.ruizurraca.healthmanager.domain.repository.DiagnosticsLogger
import com.ruizurraca.healthmanager.domain.repository.HealthRepository
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/**
 * Logs, for the last few days, Health Connect's de-duplicated step total next to the naive sum
 * over this app's cached raw records, broken down by writing app.
 *
 * This exists to answer a specific question on real device data: whether inflated step counts
 * come from several apps recording the same activity. Two or more packages with near-equal
 * counts and a ratio around 2.0 is the signature.
 */
class LogStepsDiagnosticsUseCase @Inject constructor(
    private val healthRepository: HealthRepository,
    private val diagnosticsLogger: DiagnosticsLogger
) {

    suspend operator fun invoke(
        days: Int = DEFAULT_DAYS,
        zone: ZoneId = ZoneId.systemDefault()
    ) {
        val today = LocalDate.now(zone)
        val firstDate = today.minusDays((days - 1).toLong())

        val aggregated = healthRepository
            .fetchDailyStepTotalsFromHealthConnect(firstDate, today.plusDays(1))
            .associateBy { it.date }

        val rawRecords = healthRepository.getStepsRecords(
            firstDate.atStartOfDay(zone).toInstant(),
            today.plusDays(1).atStartOfDay(zone).toInstant()
        )

        AggregationWindows.datesBetween(firstDate, today).forEach { date ->
            val breakdown = StepsSourceDiagnostics.breakdown(
                date = date,
                rawRecords = rawRecords,
                aggregatedTotal = aggregated[date]?.count ?: 0L,
                zone = zone
            )
            diagnosticsLogger.log(StepsSourceDiagnostics.format(breakdown))
        }
    }

    private companion object {
        const val DEFAULT_DAYS = 3
    }
}
