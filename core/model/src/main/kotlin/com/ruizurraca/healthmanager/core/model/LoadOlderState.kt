package com.ruizurraca.healthmanager.core.model

/** What the list footer shows (ADR-032); one row of the decision table in `P15-08`. */
enum class LoadOlderState {
    HIDDEN,
    NEEDS_ACCESS,
    AVAILABLE,
    LOADING,
}
