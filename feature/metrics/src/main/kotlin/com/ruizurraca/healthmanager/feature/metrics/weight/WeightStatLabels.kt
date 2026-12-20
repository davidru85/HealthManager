package com.ruizurraca.healthmanager.feature.metrics.weight

/**
 * The four statistics' captions as resource ids, bound in `:app`. The mapper stays pure and the
 * ViewModel never depends on a resource table.
 */
interface WeightStatLabels {
    fun current(): Int

    fun min(): Int

    fun max(): Int

    fun change(): Int
}
