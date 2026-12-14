package com.ruizurraca.healthmanager.core.data.mapping

import com.ruizurraca.healthmanager.core.healthconnect.HcAvailability
import com.ruizurraca.healthmanager.core.model.HealthAvailability

fun HcAvailability.toDomain(): HealthAvailability =
    when (this) {
        HcAvailability.AVAILABLE -> HealthAvailability.AVAILABLE
        HcAvailability.UPDATE_REQUIRED -> HealthAvailability.UPDATE_REQUIRED
        HcAvailability.UNAVAILABLE -> HealthAvailability.UNAVAILABLE
    }
