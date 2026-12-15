package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.TransactionRunner
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Source priority has no runner of its own: it is a ranking the dedup appliers read. */
@Module
@InstallIn(SingletonComponent::class)
object SourcePriorityModule {
    @Provides
    @Singleton
    fun sourcePriorityStore(
        database: HealthDatabase,
        transactionRunner: TransactionRunner,
    ): com.ruizurraca.healthmanager.core.data.sync.SourcePriorityStore =
        com.ruizurraca.healthmanager.core.data.sync.SourcePriorityStore(
            sourcePriorityDao = database.sourcePriorityDao(),
            transactionRunner = transactionRunner,
        )
}
