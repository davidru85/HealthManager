package com.ruizurraca.healthmanager.data.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class AppDatabaseTest {

    private lateinit var db: AppDatabase
    private lateinit var stepsDao: StepsDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        stepsDao = db.stepsDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun insertAndGetSteps() = runBlocking {
        val now = Instant.now()
        val steps = listOf(
            StepsEntity(
                id = "steps_1",
                lastModifiedTime = now,
                packageName = "com.example",
                startTime = now,
                endTime = now.plusSeconds(3600),
                count = 1500
            )
        )

        stepsDao.insertSteps(steps)

        val retrievedFlow = stepsDao.getStepsFlow().first()
        assertEquals(1, retrievedFlow.size)
        assertEquals("steps_1", retrievedFlow[0].id)
        assertEquals(1500L, retrievedFlow[0].count)
    }

    @Test
    fun upsertStepsPreventsDuplicates() = runBlocking {
        val now = Instant.now()
        val steps1 = StepsEntity("steps_1", now, "com.example", now, now.plusSeconds(3600), 1000)
        val steps2 = StepsEntity("steps_1", now, "com.example", now, now.plusSeconds(3600), 2000)

        stepsDao.insertSteps(listOf(steps1))
        stepsDao.insertSteps(listOf(steps2)) // Upsert

        val retrievedFlow = stepsDao.getStepsFlow().first()
        assertEquals(1, retrievedFlow.size)
        assertEquals(2000L, retrievedFlow[0].count) // Value should be updated
    }

    @Test
    fun deleteSteps() = runBlocking {
        val now = Instant.now()
        val steps1 = StepsEntity("steps_1", now, "com.example", now, now.plusSeconds(3600), 1000)
        val steps2 = StepsEntity("steps_2", now, "com.example", now, now.plusSeconds(3600), 2000)

        stepsDao.insertSteps(listOf(steps1, steps2))
        stepsDao.deleteSteps(listOf("steps_1"))

        val retrievedFlow = stepsDao.getStepsFlow().first()
        assertEquals(1, retrievedFlow.size)
        assertEquals("steps_2", retrievedFlow[0].id)
    }
}
