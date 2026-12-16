package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.data.di.ApplicationScope
import com.ruizurraca.healthmanager.core.data.di.DefaultDispatcher
import com.ruizurraca.healthmanager.core.data.di.IoDispatcher
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

/** The only place allowed to read the dispatchers. */
@Module
@InstallIn(SingletonComponent::class)
object CoroutinesModule {
    @Provides
    @IoDispatcher
    fun io(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @DefaultDispatcher
    fun defaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

    /**
     * The application scope carries a handler because an exception escaping `launch` on this scope
     * goes to the thread's uncaught handler and kills the process. The handler logs the class name
     * and does not rethrow: the coordinator has already classified and published the failure, so
     * crashing again would only lose the screen.
     */
    @Provides
    @Singleton
    @ApplicationScope
    fun applicationScope(
        @DefaultDispatcher dispatcher: CoroutineDispatcher,
        logger: com.ruizurraca.healthmanager.core.data.sync.SyncLogger,
    ): CoroutineScope =
        CoroutineScope(
            SupervisorJob() +
                dispatcher +
                CoroutineExceptionHandler { _, throwable ->
                    // Class only: the message may carry a health value or a date.
                    logger.logFailure("application scope: ${throwable.javaClass.simpleName}")
                },
        )
}
