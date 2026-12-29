package com.ruizurraca.healthmanager.feature.weight.weight

/** The detail's four captions plus its "no previous" sentence, bound in `:app`. */
interface WeightDetailLabels {
    fun date(): Int

    fun change(): Int

    fun source(): Int

    fun weight(): Int

    fun noPreviousText(): String
}
