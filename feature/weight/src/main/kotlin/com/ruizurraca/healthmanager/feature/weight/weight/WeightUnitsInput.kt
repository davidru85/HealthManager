package com.ruizurraca.healthmanager.feature.weight.weight

import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.format.UnitSystemResolver
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import javax.inject.Inject

/**
 * The three inputs the weight detail needs to render an entry in the reader's units, in one injected
 * value: like `LoadOlderDeps`, they always travel together and the ViewModel is at its parameter
 * limit.
 */
class WeightUnitsInput
    @Inject
    constructor(
        val units: UnitSystemResolver,
        val localeProvider: LocaleProvider,
        val settings: SettingsRepository,
    )
