package com.ruizurraca.healthmanager.feature.settings

import com.ruizurraca.healthmanager.core.domain.usecase.DeleteTypeDataUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveRevocationPromptUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.UnlinkUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.WipeLocalDataUseCase

/**
 * The four data-lifecycle use cases, grouped because the settings ViewModel already takes its sync
 * and preference collaborators individually and a ninth parameter says less than one named group.
 */
data class DataLifecycleCollaborators(
    val wipe: WipeLocalDataUseCase,
    val unlink: UnlinkUseCase,
    val deleteTypes: DeleteTypeDataUseCase,
    val observeRevocation: ObserveRevocationPromptUseCase,
)
