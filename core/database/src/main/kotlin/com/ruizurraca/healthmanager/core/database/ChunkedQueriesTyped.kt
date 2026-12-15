package com.ruizurraca.healthmanager.core.database

import com.ruizurraca.healthmanager.core.database.dao.ExerciseDao
import com.ruizurraca.healthmanager.core.database.dao.SleepDao
import com.ruizurraca.healthmanager.core.database.dao.WeightDao
import com.ruizurraca.healthmanager.core.database.model.RecordDates
import com.ruizurraca.healthmanager.core.database.model.RecordVersion

/** The same 500-id chunking for the typed DAOs, kept in its own file for the file-function limit. */
suspend fun WeightDao.findVersionsChunked(ids: List<String>): List<RecordVersion> =
    if (ids.isEmpty()) emptyList() else ids.chunked(IN_CLAUSE_CHUNK).flatMap { findVersions(it) }

suspend fun WeightDao.findDatesChunked(ids: List<String>): List<RecordDates> =
    if (ids.isEmpty()) emptyList() else ids.chunked(IN_CLAUSE_CHUNK).flatMap { findDates(it) }

suspend fun WeightDao.deleteByIdsChunked(ids: List<String>) {
    if (ids.isEmpty()) return
    ids.chunked(IN_CLAUSE_CHUNK).forEach { deleteByIds(it) }
}

suspend fun ExerciseDao.findVersionsChunked(ids: List<String>): List<RecordVersion> =
    if (ids.isEmpty()) emptyList() else ids.chunked(IN_CLAUSE_CHUNK).flatMap { findVersions(it) }

suspend fun ExerciseDao.findDatesChunked(ids: List<String>): List<RecordDates> =
    if (ids.isEmpty()) emptyList() else ids.chunked(IN_CLAUSE_CHUNK).flatMap { findDates(it) }

suspend fun ExerciseDao.deleteByIdsChunked(ids: List<String>) {
    if (ids.isEmpty()) return
    ids.chunked(IN_CLAUSE_CHUNK).forEach { deleteByIds(it) }
}

suspend fun SleepDao.findVersionsChunked(ids: List<String>): List<RecordVersion> =
    if (ids.isEmpty()) emptyList() else ids.chunked(IN_CLAUSE_CHUNK).flatMap { findVersions(it) }

suspend fun SleepDao.findDatesChunked(ids: List<String>): List<RecordDates> =
    if (ids.isEmpty()) emptyList() else ids.chunked(IN_CLAUSE_CHUNK).flatMap { findDates(it) }

suspend fun SleepDao.deleteByIdsChunked(ids: List<String>) {
    if (ids.isEmpty()) return
    ids.chunked(IN_CLAUSE_CHUNK).forEach { deleteByIds(it) }
}
