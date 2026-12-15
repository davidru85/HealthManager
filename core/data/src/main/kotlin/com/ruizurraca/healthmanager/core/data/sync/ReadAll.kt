package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType

/**
 * Follows `nextPageToken` until the block is exhausted.
 *
 * The SDK returns at most 1000 records per call. Reading once was silently dropping everything past
 * the first page: steps totals stayed right because they come from the aggregate API, but stored
 * records, exercise sessions, sleep sessions, weight and heart-rate samples were incomplete. A
 * wearable easily produces more than 1000 heart-rate samples in a week.
 *
 * Each page is handed to [onPage] so the caller can apply it in its own transaction; only the caller
 * knows which page is the last one, and therefore when the import cursor may advance.
 */
internal suspend fun HealthConnectDataSource.readAll(
    type: HealthDataType,
    window: TimeWindow,
    recordClasses: Set<HcRecordClass>,
    onPage: suspend (HcRecordsPage) -> Unit,
) {
    var token: String? = null
    do {
        val page = read(type, window, token, recordClasses)
        onPage(page)
        token = page.nextPageToken
    } while (token != null)
}
