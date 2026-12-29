package com.ruizurraca.healthmanager.core.ui

import com.ruizurraca.healthmanager.core.model.SyncFailure

/**
 * The reason line under the error title (P16-25). One exhaustive `when`, so a new failure class
 * cannot silently read as "unknown".
 */
fun SyncFailure.messageRes(): Int =
    when (this) {
        SyncFailure.PermissionMissing -> R.string.sync_error_permission_missing
        SyncFailure.Unavailable -> R.string.sync_error_unavailable
        SyncFailure.QuotaExceeded -> R.string.sync_error_quota
        SyncFailure.Transient -> R.string.sync_error_transient
        SyncFailure.StorageError -> R.string.sync_error_storage
        is SyncFailure.Unexpected -> R.string.sync_error_unexpected
    }
