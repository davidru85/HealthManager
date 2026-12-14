package com.ruizurraca.healthmanager.core.data.sync

import android.database.sqlite.SQLiteFullException
import com.ruizurraca.healthmanager.core.model.SyncFailure
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SyncExceptionMapperTest {
    private val lines = mutableListOf<String>()
    private val logger = SyncLogger { lines += it }
    private val mapper = SyncExceptionMapper(logger)

    @Test
    fun `given a security exception when mapping then permission is missing`() {
        assertEquals(SyncFailure.PermissionMissing, mapper.map(SecurityException("denied")))
    }

    @Test
    fun `given an io exception when mapping then it is transient`() {
        assertEquals(SyncFailure.Transient, mapper.map(java.io.IOException("boom")))
    }

    @Test
    fun `given a remote exception when mapping then it is transient`() {
        assertEquals(SyncFailure.Transient, mapper.map(android.os.RemoteException()))
    }

    @Test
    fun `given a full database when mapping then it is a storage error`() {
        assertEquals(SyncFailure.StorageError, mapper.map(SQLiteFullException("disk")))
    }

    @Test
    fun `given a class whose name contains quota when mapping then it is not quota`() {
        val error = IllegalStateException("QuotaExceededException")

        assertEquals(SyncFailure.Unexpected("java.lang.IllegalStateException"), mapper.map(error))
    }

    @Test
    fun `given an unknown exception when mapping then it is unexpected with its class`() {
        val error = IllegalArgumentException("nope")

        assertEquals(SyncFailure.Unexpected("java.lang.IllegalArgumentException"), mapper.map(error))
    }

    @Test
    fun `given a cancellation when mapping then it is rethrown`() {
        assertFailsWith<CancellationException> { mapper.map(CancellationException("cancelled")) }
    }

    @Test
    fun `given a throwable that is not an exception when mapping then it is not caught`() {
        assertFailsWith<OutOfMemoryError> { mapper.map(OutOfMemoryError("memory")) }
    }

    @Test
    fun `given any failure when logging then the line carries metadata and no message`() {
        mapper.map(SecurityException("secret detail"))

        val line = lines.single()

        assertTrue(line.contains("class=java.lang.SecurityException"), line)
        assertTrue(line.contains("failure="), line)
        assertFalse(line.contains("secret detail"), line)
    }

    @Test
    fun `given a quota class when mapping then it maps by type not by name`() {
        val mapped = mapper.map(IllegalStateException("QuotaExceeded"))

        assertTrue(mapped is SyncFailure.Unexpected)
        assertFalse(mapped.errorClass.contains("Quota"))
    }
}
