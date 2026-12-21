package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * The refresh button of every metrics screen. The coordinator publishes `SyncStatus.Failed` before it
 * throws, so the screen already says why; letting the exception escape would kill the process.
 */
internal fun ViewModel.requestManualSync(requestSync: RequestSyncUseCase) {
    viewModelScope.launch {
        runCatching { requestSync(SyncTrigger.MANUAL) }
            .onFailure { if (it is CancellationException) throw it }
    }
}
