package com.ruizurraca.healthmanager.feature.dashboard

/**
 * How many grid columns each card takes: normally one, with the last card widened to two when the
 * count is odd. The rule is here, as a pure function, so the layout is testable without Compose.
 */
object GridLayoutPolicy {
    fun spans(count: Int): List<Int> {
        require(count >= 0) { "a card count cannot be negative" }
        return when {
            count == 0 -> emptyList()
            count == 1 -> listOf(2)
            count % 2 == 1 -> List(count - 1) { 1 } + 2
            else -> List(count) { 1 }
        }
    }
}
