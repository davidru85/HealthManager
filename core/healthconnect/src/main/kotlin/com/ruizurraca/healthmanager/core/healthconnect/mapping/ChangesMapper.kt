package com.ruizurraca.healthmanager.core.healthconnect.mapping

import androidx.health.connect.client.changes.Change
import androidx.health.connect.client.changes.DeletionChange
import androidx.health.connect.client.changes.UpsertionChange
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.mapping.RecordMapping.toHcRecord

/**
 * Keeps the last change per record id, so the upsert and deletion lists are disjoint (SC-22): an id
 * upserted then deleted appears only as a deletion, and vice versa.
 */
fun mapChanges(
    changes: List<Change>,
    nextToken: String,
    hasMore: Boolean,
    tokenExpired: Boolean,
): HcChangesPage {
    if (tokenExpired) {
        return HcChangesPage(
            upserts = emptyList(),
            deletedIds = emptyList(),
            nextToken = nextToken,
            hasMore = false,
            tokenExpired = true,
        )
    }
    val upserts = LinkedHashMap<String, HcRecord>()
    val deletions = LinkedHashSet<String>()
    changes.forEach { change ->
        when (change) {
            is UpsertionChange -> {
                val record = change.record.toHcRecord() ?: return@forEach
                deletions.remove(record.id)
                upserts[record.id] = record
            }

            is DeletionChange -> {
                upserts.remove(change.recordId)
                deletions.add(change.recordId)
            }
        }
    }
    return HcChangesPage(
        upserts = upserts.values.toList(),
        deletedIds = deletions.toList(),
        nextToken = nextToken,
        hasMore = hasMore,
        tokenExpired = false,
    )
}
