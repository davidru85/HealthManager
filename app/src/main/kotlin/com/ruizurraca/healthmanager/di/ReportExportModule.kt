package com.ruizurraca.healthmanager.di

import android.content.Context
import com.ruizurraca.healthmanager.export.FileReportFiles
import com.ruizurraca.healthmanager.feature.insights.export.ReportFiles
import com.ruizurraca.healthmanager.feature.insights.export.ReportWords
import com.ruizurraca.healthmanager.feature.insights.export.ResourceWords
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object ReportExportModule {
    @Provides
    fun reportFiles(files: FileReportFiles): ReportFiles = files

    @Provides
    fun reportWords(
        @ApplicationContext context: Context,
    ): ReportWords = ResourceWords(context)
}
