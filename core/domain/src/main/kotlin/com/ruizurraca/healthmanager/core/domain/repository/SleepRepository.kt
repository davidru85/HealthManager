package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.SleepDay
import com.ruizurraca.healthmanager.core.model.SleepDetail
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface SleepRepository {
    fun observeDays(days: ClosedRange<LocalDate>): Flow<List<SleepDay>>

    /**
     * The night that contains [sessionId], or the nap itself: a detail opens for either, and the
     * merge is what makes a split night's second card show the whole night.
     */
    fun observeDetail(sessionId: String): Flow<SleepDetail?>
}
