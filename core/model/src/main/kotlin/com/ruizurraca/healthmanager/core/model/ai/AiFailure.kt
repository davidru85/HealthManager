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

    data class Unknown(
        val errorClass: String,
    ) : AiFailure
}
