package com.ruizurraca.healthmanager.core.data.sync.steps

import com.ruizurraca.healthmanager.core.database.model.StepsChangePage
import kotlin.test.Test
import kotlin.test.assertEquals

class StepsSyncerTest {
    @Test
    fun `given a record spanning midnight when applying then both days are dirty`() {
        val page = StepsFixtures.spanningMidnight()

        val days = StepsFixtures.applierDirtyDays(page)

        assertEquals(listOf(StepsFixtures.DAY_13, StepsFixtures.DAY_14), days.sorted())
    }

    @Test
    fun `given an id after window end on the same local date when reconciling then it is not a candidate`() {
        val ids = StepsFixtures.candidates(listOf(StepsFixtures.CANDIDATE_OUTSIDE, StepsFixtures.CANDIDATE_INSIDE))

        assertEquals(listOf(StepsFixtures.CANDIDATE_INSIDE), ids)
    }

    @Test
    fun `given a record beginning before the window and ending inside it then its id is a candidate`() {
        val ids = StepsFixtures.candidates(listOf(StepsFixtures.CANDIDATE_STRADDLING))

        assertEquals(listOf(StepsFixtures.CANDIDATE_STRADDLING), ids)
    }

    @Test
    fun `given no aggregate bucket for a day then its daily row is deleted not zero`() {
        val days = StepsFixtures.daysWithoutBucket(listOf(StepsFixtures.DAY_13), bucketsFor = emptySet())

        assertEquals(listOf(StepsFixtures.DAY_13), days)
    }

    @Test
    fun `given aggregation fails then daily rows and dirty rows for that group are unchanged`() {
        val result = StepsFixtures.aggregationFailure()

        assertEquals(StepsFixtures.DAY_13, result.pendingDay)
        assertEquals(0, result.dailyRowsDeleted)
    }

    @Test
    fun `given a page when applying then the token is stored with the page`() {
        val page =
            StepsChangePage(
                upserts = emptyList(),
                deletedIds = emptyList(),
                nextToken = "t1",
                tokenObtainedAtEpochMs = 1,
            )

        val applied = StepsFixtures.applierResult(page)

        assertEquals("t1", applied.storedToken)
    }
}
