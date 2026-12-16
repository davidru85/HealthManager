package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.DataLifecycleRepository
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.model.DATA_TYPE_ORDER
import com.ruizurraca.healthmanager.core.model.HealthDataType

/**
 * Deletes the selected types, one transaction each, in `DATA_TYPE_ORDER` so two runs with the same
 * set delete in the same sequence.
 *
 * The batch is **not** one transaction: a failure stops it and leaves the types already deleted
 * deleted. Only a type that actually deleted loses its pending prompt, so a retry asks about the
 * ones that remain and never re-asks about ones that are gone.
 */
class DeleteTypeDataUseCase(
    private val repository: DataLifecycleRepository,
    private val settings: SettingsRepository,
) {
    suspend operator fun invoke(types: Set<HealthDataType>) {
        val ordered = DATA_TYPE_ORDER.filter { it in types }
        for (type in ordered) {
            // A throw stops the batch on purpose: continuing would delete types the user did not
            // get to see fail, and the prompt for them must survive.
            repository.deleteLocalData(type)
            settings.clearPendingRevocationPrompt(type)
        }
    }
}
