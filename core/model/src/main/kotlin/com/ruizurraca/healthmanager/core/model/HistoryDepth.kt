package com.ruizurraca.healthmanager.core.model

/** How far back a list shows, and how far its type has been imported (ADR-032). */
enum class HistoryDepth(
    val days: Int,
) {
    THIRTY_DAYS(DAYS_IN_THIRTY_DAYS),
    THREE_MONTHS(DAYS_IN_THREE_MONTHS),
    ONE_YEAR(DAYS_IN_A_YEAR),
    ;

    fun next(): HistoryDepth? = entries.getOrNull(ordinal + 1)
}

/** The three depths, named once so a screen or a test cannot drift from them. */
private const val DAYS_IN_THIRTY_DAYS = 30
private const val DAYS_IN_THREE_MONTHS = 90
private const val DAYS_IN_A_YEAR = 365

/**
 * [requested] is what the user asked for; [loaded] is what the import has already covered and what
 * the list shows. They differ only while a load runs, and after a failure [loaded] is the truth.
 */
data class HistoryDepthState(
    val requested: HistoryDepth,
    val loaded: HistoryDepth,
)
