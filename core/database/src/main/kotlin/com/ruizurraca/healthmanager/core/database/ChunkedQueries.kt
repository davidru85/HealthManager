package com.ruizurraca.healthmanager.core.database

import com.ruizurraca.healthmanager.core.database.dao.CaloriesDao
import com.ruizurraca.healthmanager.core.database.dao.DirtyDayDao
import com.ruizurraca.healthmanager.core.database.dao.SleepDao
import com.ruizurraca.healthmanager.core.database.dao.StepsDao
import com.ruizurraca.healthmanager.core.database.dao.WeightDao
import com.ruizurraca.healthmanager.core.database.model.RecordDates
import com.ruizurraca.healthmanager.core.database.model.RecordVersion
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.LocalDate

/** SQLite binds at most 999 variables per statement; every id/date list is chunked at 500. */
const val IN_CLAUSE_CHUNK: Int = 500

suspend fun StepsDao.findVersionsChunked(ids: List<String>): List<RecordVersion> =
    if (ids.isEmpty()) emptyList() else ids.chunked(IN_CLAUSE_CHUNK).flatMap { findVersions(it) }

suspend fun StepsDao.findDatesChunked(ids: List<String>): List<RecordDates> =
    if (ids.isEmpty()) emptyList() else ids.chunked(IN_CLAUSE_CHUNK).flatMap { findDates(it) }

suspend fun StepsDao.deleteByIdsChunked(ids: List<String>) {
    if (ids.isEmpty()) return
    ids.chunked(IN_CLAUSE_CHUNK).forEach { deleteByIds(it) }
}

suspend fun DirtyDayDao.removeChunked(
    type: HealthDataType,
    dates: List<LocalDate>,
) {
    if (dates.isEmpty()) return
    dates.chunked(IN_CLAUSE_CHUNK).forEach { remove(type, it) }
}

suspend fun CaloriesDao.findVersionsChunked(ids: List<String>): List<RecordVersion> =
    if (ids.isEmpty()) emptyList() else ids.chunked(IN_CLAUSE_CHUNK).flatMap { findVersions(it) }

suspend fun CaloriesDao.findDatesChunked(ids: List<String>): List<RecordDates> =
    if (ids.isEmpty()) emptyList() else ids.chunked(IN_CLAUSE_CHUNK).flatMap { findDates(it) }

suspend fun CaloriesDao.deleteByIdsChunked(ids: List<String>) {
    if (ids.isEmpty()) return
    ids.chunked(IN_CLAUSE_CHUNK).forEach { deleteByIds(it) }
}
