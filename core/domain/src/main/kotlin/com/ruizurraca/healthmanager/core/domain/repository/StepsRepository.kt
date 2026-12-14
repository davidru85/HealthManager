package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.DailySteps
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface StepsRepository {
    /** Emits only days that have data; days without a row are absent (never zero). */
    fun observeDaily(days: ClosedRange<LocalDate>): Flow<List<DailySteps>>
}
