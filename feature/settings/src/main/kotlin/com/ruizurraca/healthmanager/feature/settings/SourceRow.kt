package com.ruizurraca.healthmanager.feature.settings

/** One source in the priority list; [label] is already resolved, never a raw package name guess. */
data class SourceRow(
    val packageName: String,
    val label: String,
)
