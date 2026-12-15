package com.ruizurraca.healthmanager.core.data.sync.calories

/**
 * The total/active rule for one calories day, as a pure function so the decision is testable
 * without a database:
 *
 * - total is the primary metric; when the aggregate returns it, it replaces the stored value.
 * - active is optional. When its permission is granted, the aggregate's answer replaces it,
 *   **including a missing answer becoming null**. When it is not granted, the stored value is
 *   preserved: losing an optional permission must never erase data the user could still see.
 * - a row with both values null is not stored at all; that is "no data", not "0 kcal".
 */
data class CaloriesDayValues(
    val totalKcal: Double?,
    val activeKcal: Double?,
) {
    companion object {
        fun combine(
            previous: CaloriesDayValues?,
            total: Double?,
            active: Double?,
            activeGranted: Boolean,
        ): CaloriesDayValues? {
            val nextActive =
                when {
                    activeGranted -> active
                    else -> previous?.activeKcal
                }
            val next = CaloriesDayValues(totalKcal = total, activeKcal = nextActive)
            return if (next.totalKcal == null && next.activeKcal == null) null else next
        }
    }
}
