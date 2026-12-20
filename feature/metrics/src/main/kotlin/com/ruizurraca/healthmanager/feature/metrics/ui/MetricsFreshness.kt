package com.ruizurraca.healthmanager.feature.metrics.ui

/** The freshness line as a screen receives it: text already formatted, and whether it is stale. */
data class MetricsFreshness(
    val text: String,
    val isStale: Boolean,
)
