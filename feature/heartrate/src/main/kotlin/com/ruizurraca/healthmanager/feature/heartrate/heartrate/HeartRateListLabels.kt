package com.ruizurraca.healthmanager.feature.heartrate.heartrate

/** The unit, the range and the count copy, bound to resources in `:app`. */
interface HeartRateListLabels {
    fun unit(): String

    fun range(
        min: String,
        max: String,
    ): String

    fun samples(count: String): String
}
