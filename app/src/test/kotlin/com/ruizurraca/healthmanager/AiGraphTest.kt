package com.ruizurraca.healthmanager

import com.ruizurraca.healthmanager.core.domain.ai.AiProvider
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject
import kotlin.test.assertEquals

@HiltAndroidTest
@Config(application = HiltTestApplication::class)
@RunWith(RobolectricTestRunner::class)
class AiGraphTest {
    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @Inject
    lateinit var providers: List<@JvmSuppressWildcards AiProvider>

    @Test
    fun `given the hilt graph then the providers exist in the order of automatic mode`() {
        hiltRule.inject()

        assertEquals(AiProviderId.entries, providers.map { it.id })
    }
}
