package com.ruizurraca.healthmanager.core.database.access

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Why opening the database failed, when the cause is known. */
enum class DatabaseOpenState { OPEN, OPEN_FAILED, KEY_LOST }

/**
 * What the last open attempt did, for diagnostics that must stay free of key material and paths.
 *
 * Only the enum is recorded: a failure class is enough to tell "key lost" from "storage failed", and the
 * exception message is never kept because it can carry a file path or a passphrase fragment.
 */
class DatabaseOpenStateStore {
    private val mutable = MutableStateFlow(DatabaseOpenState.OPEN)

    val state: StateFlow<DatabaseOpenState> = mutable.asStateFlow()

    fun record(state: DatabaseOpenState) {
        mutable.value = state
    }
}
