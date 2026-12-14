package com.ruizurraca.healthmanager.core.healthconnect.mapping

import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.StepsRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord

/**
 * Dispatches an SDK record to its DTO. Only steps is implemented now; the other types arrive with
 * their own slice (P5-13), so an unsupported class is skipped instead of guessed.
 */
internal object RecordMapping {
    fun Record.toHcRecord(): HcRecord? =
        when (this) {
            is StepsRecord -> toHcStepsRecord()
            else -> null
        }
}
