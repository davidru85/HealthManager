package com.ruizurraca.healthmanager.feature.weight

import com.ruizurraca.healthmanager.core.model.ImportProgress

/** How the record's date is described; today and yesterday read better than a date. */
sealed interface WeightDate {
    data object Today : WeightDate

    data object Yesterday : WeightDate

    data class Absolute(
        val text: String,
    ) : WeightDate
}

enum class TrendDirection { UP, DOWN, UNCHANGED }

/** The change since the previous record, with an icon and a sign so it is never colour alone. */
data class WeightTrend(
    val magnitude: String,
    val direction: TrendDirection,
)

data class WeightContent(
    val value: String,
    val date: WeightDate,
    val trend: WeightTrend?,
)

sealed interface WeightCardUiState {
    data object Loading : WeightCardUiState

    data class Content(
        val content: WeightContent,
    ) : WeightCardUiState

    data object NoData : WeightCardUiState

    data class Importing(
        val progress: ImportProgress,
        val content: WeightContent?,
    ) : WeightCardUiState

    data class PermissionMissing(
        val cached: WeightContent?,
    ) : WeightCardUiState
}
