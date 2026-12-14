package com.ruizurraca.healthmanager.core.model

/** Why a sync attempt failed, mapped from the Health Connect SDK by `:core:data` (SC-13). */
sealed interface SyncFailure {
    data object PermissionMissing : SyncFailure

    data object Unavailable : SyncFailure

    data object QuotaExceeded : SyncFailure

    data object Transient : SyncFailure

    data object StorageError : SyncFailure

    data class Unexpected(
        val errorClass: String,
    ) : SyncFailure
}
