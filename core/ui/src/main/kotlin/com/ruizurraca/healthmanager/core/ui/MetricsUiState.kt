package com.ruizurraca.healthmanager.core.ui

/**
 * The one state shape every list and detail screen uses.
 *
 * `Failed` and `PermissionMissing` carry the cache: stale data with an explanation beats a blank screen,
 * and the project's rule is that content is never replaced by a spinner after the first emission.
 * `NoData` is a real "there is nothing stored", never a zero: a zero is [Content] holding a zero.
 */
sealed interface MetricsUiState<out T> {
    /** Until Room's first emission only. Never after. */
    data object Loading : MetricsUiState<Nothing>

    data class Content<T>(
        val value: T,
    ) : MetricsUiState<T>

    /** The query ran and returned nothing. One centred line, no retry button. */
    data object NoData : MetricsUiState<Nothing>

    /**
     * The type has never synced: distinct from "no records", which means the query ran and found
     * nothing. One centred line (P16-25).
     */
    data object NotSynced : MetricsUiState<Nothing>

    /** A type whose permission was revoked. [cached] is rendered below the chip when it exists. */
    data class PermissionMissing<T>(
        val cached: T?,
    ) : MetricsUiState<T>

    /** A failed sync or query. [cached] stays visible above the banner. */
    data class Failed<T>(
        val cached: T?,
        val reason: com.ruizurraca.healthmanager.core.model.SyncFailure,
    ) : MetricsUiState<T>
}
