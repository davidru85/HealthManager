package com.ruizurraca.healthmanager.core.data.legacy

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject

/**
 * Deletes the v1 database on first launch. Idempotent: an absent file is success. The WorkManager
 * cancellation and the completion flag belong to P6-08.
 */
class LegacyDatabaseCleaner
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        /** Whether the v1 database is still on disk. Asked only after a failed delete. */
        fun exists(): Boolean = context.getDatabasePath(LEGACY_DATABASE).exists()

        suspend fun deleteLegacyDatabase() {
            val path: File = context.getDatabasePath(LEGACY_DATABASE)
            context.deleteDatabase(LEGACY_DATABASE)
            check(!path.exists()) { "legacy database still exists after deletion" }
        }

        companion object {
            const val LEGACY_DATABASE = "health_manager_database"
        }
    }
