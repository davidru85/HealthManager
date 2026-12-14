package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.DATA_TYPE_ORDER
import com.ruizurraca.healthmanager.core.model.HealthDataType

/** Sequential per-type sync order: cheapest and most important first. */
val SYNC_ORDER: List<HealthDataType> = DATA_TYPE_ORDER
