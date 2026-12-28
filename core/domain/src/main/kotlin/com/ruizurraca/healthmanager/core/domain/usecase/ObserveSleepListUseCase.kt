package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.metrics.ListWindows
import com.ruizurraca.healthmanager.core.domain.metrics.SleepChartMath
import com.ruizurraca.healthmanager.core.domain.repository.SleepRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SleepDay
import com.ruizurraca.healthmanager.core.model.SleepSession
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/** One card per recorded session (ADR-026); a nap is a label, not a separate grouping. */
data class SleepListEntry(
    val sessionId: String,
    val start: Instant,
    val end: Instant,
    val startOffsetSeconds: Int?,
    val endOffsetSeconds: Int?,
    val duration: Duration,
    val isNap: Boolean,
)

/** The list's data: the merged nights for the chart and the sessions for the cards. */
data class SleepListContent(
    val week: List<LocalDate>,
    /** Asleep per wake date; a date without a night is absent, not zero. */
    val nights: Map<LocalDate, Duration>,
    val entries: List<SleepListEntry>,
) {
    val average: Duration? = SleepChartMath.average(nights.values)
    val best: Duration? = SleepChartMath.best(nights.values)
}

/**
 * The sleep list: the seven-day chart reads the merged night (ADR-013), the cards read each recorded
 * session (`[Q9]=B`, ADR-026), so a split night is two cards and one bar.
 */
class ObserveSleepListUseCase(
    private val observeToday: ObserveTodayUseCase,
    private val syncRepository: SyncRepository,
    private val sleepRepository: SleepRepository,
    private val isNap: (SleepSession) -> Boolean,
    private val depths: com.ruizurraca.healthmanager.core.domain.repository.HistoryDepthStore,
) {
    operator fun invoke() =
        typeCardFlow(
            type = HealthDataType.SLEEP,
            observeToday = observeToday,
            syncRepository = syncRepository,
            data = { today ->
                depths
                    .observe(HealthDataType.SLEEP)
                    .map { it.loaded }
                    .distinctUntilChanged()
                    .flatMapLatest { sleepRepository.observeDays(ListWindows.window(today, ListWindows.listDays(it))) }
            },
            toContent = { today, days -> toContent(today, days) },
        )

    private fun toContent(
        today: LocalDate,
        days: List<SleepDay>,
    ): SleepListContent? {
        val week = SleepChartMath.week(today)
        val weekSet = week.toSet()
        val nights =
            days
                .filter { it.date in weekSet }
                .mapNotNull { day -> day.night?.let { day.date to it.asleep } }
                .toMap()
        // One card per recorded session (ADR-026). The chart above reads the merged night, so a
        // split night is two cards and one bar; that asymmetry is deliberate.
        val entries =
            days
                .flatMap { it.sessions }
                .map { session ->
                    SleepListEntry(
                        sessionId = session.id,
                        start = session.start,
                        end = session.end,
                        startOffsetSeconds = session.startOffsetSeconds,
                        endOffsetSeconds = session.endOffsetSeconds,
                        duration = Duration.between(session.start, session.end),
                        isNap = isNap(session),
                    )
                }.sortedByDescending { it.end }
        if (entries.isEmpty()) return null
        return SleepListContent(week = week, nights = nights, entries = entries)
    }
}
