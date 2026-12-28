package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.LoadOlderState
import kotlinx.coroutines.flow.Flow

/**
 * "Load more" from the end of a list (ADR-032). The three calls exist so a screen never has to know
 * how the import runs: it observes one state, asks for one type, and reports the dialog's answer.
 */
interface HistoryRepository {
    fun observeLoadOlder(type: HealthDataType): Flow<LoadOlderState>

    /** Returns at once; the work runs in the application scope and survives the caller. */
    fun loadOlder(type: HealthDataType)

    /** After the system dialog for the history permission closes. */
    fun onAccessResult(type: HealthDataType)
}
