package com.ruizurraca.healthmanager.core.ui

/**
 * Whether the current state renders a Room-backed result, which is the cache the quiet-refresh rule
 * reads (P17-01). A valid zero is [MetricsUiState.Content] and therefore cached; `NoData`,
 * `NotSynced` and `Loading` mean there is no stored row, so the surface keeps its running visual.
 */
val MetricsUiState<*>.hasCachedContent: Boolean
    get() =
        when (this) {
            is MetricsUiState.Content -> true
            is MetricsUiState.PermissionMissing -> cached != null
            is MetricsUiState.Failed -> cached != null
            MetricsUiState.Loading, MetricsUiState.NoData, MetricsUiState.NotSynced -> false
        }
