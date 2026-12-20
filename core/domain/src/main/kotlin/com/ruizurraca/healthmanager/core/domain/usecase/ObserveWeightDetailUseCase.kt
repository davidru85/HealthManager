package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.metrics.ListWindows
import com.ruizurraca.healthmanager.core.domain.repository.AppLabelRepository
import com.ruizurraca.healthmanager.core.domain.repository.WeightRepository
import com.ruizurraca.healthmanager.core.model.WeightEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/** One entry with what the detail needs; [previous] is null for the oldest entry. */
data class WeightDetail(
    val entry: WeightEntry,
    val previous: WeightEntry?,
    /** The 365-day window, oldest first, for the chart. */
    val trend: List<WeightEntry>,
    val sourceLabel: String,
) {
    /** Latest minus previous, or null when there is no previous entry. */
    val change: Double? = previous?.let { entry.kg - it.kg }
}

/**
 * One weight entry by id (ADR-016). A missing id yields `NO_DATA`, so a deleted entry keeps the
 * header and says `No records`, and the change is always against the previous **entry**, never a
 * daily aggregate.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ObserveWeightDetailUseCase(
    private val weight: WeightRepository,
    private val labels: AppLabelRepository,
) {
    operator fun invoke(id: String): Flow<WeightDetail?> =
        weight.observeEntry(id).flatMapLatest { entry ->
            if (entry == null) {
                flowOf(null)
            } else {
                combine(
                    weight.observePreviousBefore(entry.time),
                    weight.observeEntries(ListWindows.window(entry.localDate, ListWindows.WEIGHT_DAYS)),
                ) { previous, window ->
                    WeightDetail(
                        entry = entry,
                        previous = previous,
                        trend = window.sortedBy { it.time },
                        sourceLabel = labels.labelFor(entry.originPackage),
                    )
                }
            }
        }
}
