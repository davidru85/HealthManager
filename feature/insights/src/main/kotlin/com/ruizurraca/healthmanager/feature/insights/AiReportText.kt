package com.ruizurraca.healthmanager.feature.insights

import com.ruizurraca.healthmanager.core.model.ai.AiFailure
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId

/** Product names, which are not translated. */
internal fun AiProviderId.displayName(): String =
    when (this) {
        AiProviderId.ON_DEVICE -> "Gemini Nano"
        AiProviderId.GEMINI -> "Gemini"
        AiProviderId.OPENAI -> "OpenAI"
        AiProviderId.OPENROUTER -> "OpenRouter"
    }

internal fun AiProviderId.hintRes(): Int =
    if (this == AiProviderId.ON_DEVICE) R.string.ai_provider_local_hint else R.string.ai_provider_cloud_hint

internal fun AiReportTitle.textRes(): Int =
    when (this) {
        AiReportTitle.GENERAL -> R.string.ai_report_title_general
        AiReportTitle.TREND -> R.string.ai_report_title_trend
        AiReportTitle.DAY -> R.string.ai_report_title_day
        AiReportTitle.SESSION -> R.string.ai_report_title_session
    }

internal fun AiFailure.message(): Int =
    when (this) {
        AiFailure.NoData -> R.string.ai_no_data
        AiFailure.NoProvider -> R.string.ai_no_provider
        AiFailure.Offline -> R.string.ai_error_offline
        AiFailure.KeyRejected -> R.string.ai_error_key
        AiFailure.QuotaExceeded -> R.string.ai_error_quota
        AiFailure.Unreadable -> R.string.ai_error_unreadable
        AiFailure.WrongLanguage -> R.string.ai_error_language
        AiFailure.ConsentMissing, AiFailure.TooLarge, AiFailure.EmptyResponse, is AiFailure.Unknown ->
            R.string.ai_error_generic
    }
