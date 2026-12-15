package com.ruizurraca.healthmanager.core.data.legacy

import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.TransactionRunner
import javax.inject.Inject

/** Removes the v1 sync state, which would otherwise resume v2 from a checkpoint it never wrote. */
class DeleteLegacyData
    @Inject
    constructor(
        private val database: HealthDatabase,
        private val transactionRunner: TransactionRunner,
    ) {
        suspend fun run() {
            transactionRunner.run { database.syncStateDao().deleteAll() }
        }
    }
