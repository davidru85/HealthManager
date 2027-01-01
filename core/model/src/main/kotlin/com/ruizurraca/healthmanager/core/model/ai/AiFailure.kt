package com.ruizurraca.healthmanager.core.model.ai

/** Why there is no report. It never carries a response body, a key or a health value. */
sealed interface AiFailure {
    data object NoData : AiFailure

    data object NoProvider : AiFailure

    data object ConsentMissing : AiFailure

    data object Offline : AiFailure

    data object KeyRejected : AiFailure

    data object QuotaExceeded : AiFailure

    data object TooLarge : AiFailure

    data object EmptyResponse : AiFailure

    /** The model answered, but not with a report the app can read. */
    data object Unreadable : AiFailure

    /** The model wrote in a language other than the reader's, also when asked to translate. */
    data object WrongLanguage : AiFailure

    data class Unknown(
        val errorClass: String,
    ) : AiFailure
}
