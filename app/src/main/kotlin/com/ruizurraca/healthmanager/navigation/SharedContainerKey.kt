package com.ruizurraca.healthmanager.navigation

import com.ruizurraca.healthmanager.core.model.HealthDataType

/**
 * DESIGN §14.8: the typed key of one shared container. A card is the data type; a row is the type plus the
 * route argument, so the list and its detail build the same value from different ends.
 */
internal sealed interface SharedContainerKey {
    data class Metric(
        val type: HealthDataType,
    ) : SharedContainerKey

    data class Record(
        val type: HealthDataType,
        val id: String,
    ) : SharedContainerKey
}
