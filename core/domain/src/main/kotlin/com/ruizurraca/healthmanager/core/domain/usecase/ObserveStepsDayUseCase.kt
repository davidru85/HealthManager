package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.StepsRepository
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.HourlySteps
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/** The day's stored total and its hours; [day] is null when Health Connect returned nothing for it. */
data class StepsDayDetail(
    val day: DailySteps?,
    val hours: List<HourlySteps>,
)

/**
 * One day's detail, read from Room only. A date with no `daily_steps` row is not an error: the screen
 * renders the header and `No records`, because a deleted id must not look like a crash.
 */
class ObserveStepsDayUseCase(
    private val stepsRepository: StepsRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(date: LocalDate): Flow<StepsDayDetail> =
        combine(
            stepsRepository.observeDay(date),
            stepsRepository.observeHourlyDay(date),
        ) { day, hours ->
            StepsDayDetail(day = day, hours = hours)
        }
}
