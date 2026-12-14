package com.ruizurraca.healthmanager.di

import android.content.Context
import com.ruizurraca.healthmanager.core.data.di.IoDispatcher
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectClientProvider
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSourceImpl
import com.ruizurraca.healthmanager.core.healthconnect.healthConnectClientProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import javax.inject.Singleton

/** The SDK-owning factory lives in `:core:healthconnect`; nothing is created at injection time. */
@Module
@InstallIn(SingletonComponent::class)
object HealthConnectModule {
    @Provides
    @Singleton
    fun provider(
        @ApplicationContext context: Context,
    ): HealthConnectClientProvider = healthConnectClientProvider(context)

    /** The single SDK entry point; every repository and the debug bench go through it. */
    @Provides
    @Singleton
    fun dataSource(
        provider: HealthConnectClientProvider,
        @IoDispatcher io: CoroutineDispatcher,
    ): HealthConnectDataSource = HealthConnectDataSourceImpl(provider, io)
}
