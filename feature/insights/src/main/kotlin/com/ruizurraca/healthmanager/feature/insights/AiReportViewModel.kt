package com.ruizurraca.healthmanager.feature.insights

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.ai.AI_CONSENT_VERSION
import com.ruizurraca.healthmanager.core.domain.ai.AiAvailability
import com.ruizurraca.healthmanager.core.domain.ai.AiConsentRepository
import com.ruizurraca.healthmanager.core.domain.ai.AiOutcome
import com.ruizurraca.healthmanager.core.domain.ai.GenerateAiReportUseCase
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.model.ai.AiFailure
import com.ruizurraca.healthmanager.core.model.ai.AiLanguage
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import com.ruizurraca.healthmanager.feature.insights.export.ReportExporter
import com.ruizurraca.healthmanager.feature.insights.export.ReportFormat
import com.ruizurraca.healthmanager.feature.insights.export.SharedReport
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

/**
 * One report screen. Opening it only looks at the data and the providers; a request is made by [generate]
 * alone, behind a tap. Leaving the screen cancels it, and the report lives only as long as this object
 * (ADR-040).
 */
@HiltViewModel
class AiReportViewModel
    @Inject
    constructor(
        private val generateReport: GenerateAiReportUseCase,
        private val consent: AiConsentRepository,
        private val locale: LocaleProvider,
        formatters: Formatters,
        private val exporter: ReportExporter,
        savedState: SavedStateHandle,
    ) : ViewModel() {
        private val figures = AiReportFiguresMapper(formatters)

        private val scope: AiScope? = aiScopeOf(savedState[AiScopeArgs.KIND], savedState[AiScopeArgs.KEY])

        val title: AiReportTitle = titleOf(scope)

        private val mutableState = MutableStateFlow<AiReportUiState>(AiReportUiState.Checking)

        val state: StateFlow<AiReportUiState> = mutableState.asStateFlow()

        private val sharing = Channel<SharedReport>(Channel.BUFFERED)

        /** Each exported file, once. */
        val shares: Flow<SharedReport> = sharing.receiveAsFlow()

        private var export: Job? = null

        init {
            check()
        }

        fun export(format: ReportFormat) {
            val shown = mutableState.value as? AiReportUiState.Report ?: return
            if (export?.isActive == true) return
            mutableState.value = shown.copy(exportFailed = false)
            export =
                viewModelScope.launch {
                    try {
                        sharing.send(exporter.export(shown.report, shown.figures, format))
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (ignored: Exception) {
                        mutableState.value = shown.copy(exportFailed = true)
                    }
                }
        }

        fun allowCloud() =
            from<AiReportUiState.NeedsConsent>(AiReportUiState.Checking) {
                consent.grant()
                choose()
            }

        fun declineCloud() = from<AiReportUiState.NeedsConsent>(AiReportUiState.Checking) { choose() }

        /** [picked] is null for automatic mode. */
        fun generate(picked: AiProviderId? = null) {
            val asked = scope ?: return
            from<AiReportUiState.Choose>(AiReportUiState.Generating) {
                mutableState.value =
                    when (val outcome = generateReport(asked, deviceLanguage(), picked)) {
                        is AiOutcome.Success ->
                            AiReportUiState.Report(outcome.report, figures.map(outcome.report.facts))
                        is AiOutcome.Failure -> failed(outcome.failure)
                    }
            }
        }

        /** The phone's first language, with its region and script, as the prompts name it and as it names itself. */
        private fun deviceLanguage(): AiLanguage {
            val device = locale.deviceLocale().stripExtensions()
            return AiLanguage(
                tag = device.toLanguageTag(),
                englishName = device.getDisplayName(Locale.ENGLISH),
                nativeName = device.getDisplayName(device),
            )
        }

        fun download() =
            from<AiReportUiState.Choose>(AiReportUiState.Downloading) {
                generateReport.download().collect {}
                choose()
            }

        /** Looks again; it never sends anything by itself. */
        fun retry() {
            if (mutableState.value is AiReportUiState.Failed) {
                mutableState.value = AiReportUiState.Checking
                check()
            }
        }

        private fun check() =
            launchReporting {
                val asked = scope
                if (asked == null || !generateReport.hasData(asked)) {
                    mutableState.value = AiReportUiState.Failed(AiFailure.NoData)
                    return@launchReporting
                }
                val cloudWaiting =
                    !hasConsent() &&
                        generateReport.providers().any {
                            it.needsConsent && it.availability == AiAvailability.AVAILABLE
                        }
                if (cloudWaiting) mutableState.value = AiReportUiState.NeedsConsent else choose()
            }

        private suspend fun choose() {
            val consented = hasConsent()
            val statuses = generateReport.providers()
            val usable =
                statuses
                    .filter { it.availability == AiAvailability.AVAILABLE && (consented || !it.needsConsent) }
                    .map { it.id }
            val canDownload = statuses.any { it.availability == AiAvailability.DOWNLOADABLE }
            mutableState.value =
                if (usable.isEmpty() && !canDownload) {
                    AiReportUiState.Failed(AiFailure.NoProvider)
                } else {
                    AiReportUiState.Choose(usable, canDownload)
                }
        }

        private suspend fun hasConsent() = consent.consent.first()?.version == AI_CONSENT_VERSION

        private fun failed(failure: AiFailure): AiReportUiState =
            if (failure == AiFailure.ConsentMissing) {
                AiReportUiState.NeedsConsent
            } else {
                AiReportUiState.Failed(failure)
            }

        /** Moves to [next] at once, so a second tap finds a state it does not act on. */
        private inline fun <reified T : AiReportUiState> from(
            next: AiReportUiState,
            noinline block: suspend () -> Unit,
        ) {
            if (mutableState.value !is T) return
            mutableState.value = next
            launchReporting(block)
        }

        private fun launchReporting(block: suspend () -> Unit) {
            viewModelScope.launch {
                try {
                    block()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (ignored: Exception) {
                    // The class only: a message could carry data.
                    mutableState.value = AiReportUiState.Failed(AiFailure.Unknown(ignored.javaClass.simpleName))
                }
            }
        }
    }

private fun titleOf(scope: AiScope?): AiReportTitle =
    when (scope) {
        null, AiScope.Dashboard -> AiReportTitle.GENERAL
        is AiScope.TypeTrend -> AiReportTitle.TREND
        is AiScope.StepsDay, is AiScope.SleepNight, is AiScope.HeartRateDayScope, is AiScope.WeightEntryScope ->
            AiReportTitle.DAY
        is AiScope.ExerciseSessionScope -> AiReportTitle.SESSION
    }
