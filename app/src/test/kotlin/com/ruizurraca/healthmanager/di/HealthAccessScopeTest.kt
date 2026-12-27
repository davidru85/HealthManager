package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.data.access.HealthAccessRepositoryImpl
import org.junit.Test
import javax.inject.Singleton
import kotlin.test.assertTrue

/** The repository holds the permission snapshot and the unlink flag, so there must be only one. */
class HealthAccessScopeTest {
    @Test
    fun `given the permission repository holds state then it is a singleton`() {
        assertTrue(HealthAccessRepositoryImpl::class.java.isAnnotationPresent(Singleton::class.java))
    }
}
