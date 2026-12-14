package com.ruizurraca.healthmanager.core.database.model

/** Half-open epoch window used for reconciliation; start must precede end. */
data class EpochWindow(
    val startEpochMs: Long,
    val endEpochMs: Long,
) {
    init {
        require(startEpochMs < endEpochMs) { "startEpochMs must precede endEpochMs" }
    }
}
