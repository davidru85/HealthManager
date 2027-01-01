package com.ruizurraca.healthmanager.core.domain.ai

import com.ruizurraca.healthmanager.core.domain.metrics.ListWindows
import com.ruizurraca.healthmanager.core.model.ai.AiBudget
import com.ruizurraca.healthmanager.core.model.ai.AiPeriod
import java.time.LocalDate

/** How far back each request reaches (`docs/tasks/P19.md` §3.1). */
internal object AiWindows {
    /** Days sent one row each; a trend sends anything older as weekly rows. */
    const val DAILY_DAYS = 90

    /** The history a "usual" figure or a 30-day statistic looks at (ADR-042). */
    const val USUAL_DAYS = 30L

    /** The full days the dashboard calls "this week". */
    const val WEEK_DAYS = 7L

    /** Weight readings a COMPACT entry request carries, the entry itself included. */
    const val COMPACT_ENTRIES = 10
    private const val TREND_DAYS = 365
    private const val DASHBOARD_DAYS = 30
    private const val COMPACT_DASHBOARD_DAYS = 7
    private const val COMPACT_TREND_DAYS = 30

    fun dashboard(
        today: LocalDate,
        budget: AiBudget,
    ): AiPeriod = period(today, if (budget == AiBudget.FULL) DASHBOARD_DAYS else COMPACT_DASHBOARD_DAYS)

    fun trend(
        today: LocalDate,
        budget: AiBudget,
    ): AiPeriod = period(today, if (budget == AiBudget.FULL) TREND_DAYS else COMPACT_TREND_DAYS)

    private fun period(
        today: LocalDate,
        days: Int,
    ): AiPeriod {
        val window = ListWindows.window(today, days)
        return AiPeriod(window.start, window.endInclusive)
    }
}
