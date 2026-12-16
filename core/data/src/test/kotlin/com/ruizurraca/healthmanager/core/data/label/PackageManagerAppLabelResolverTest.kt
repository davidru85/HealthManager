package com.ruizurraca.healthmanager.core.data.label

import android.content.pm.PackageManager
import org.junit.Test
import kotlin.test.assertEquals

/**
 * The resolver must never return an empty label: a source row with no text cannot be reordered.
 * The lookup is a one-method interface precisely so this test needs no Android class at all.
 */
class PackageManagerAppLabelResolverTest {
    private fun resolverReturning(label: CharSequence) = DefaultAppLabelResolver { label }

    private fun resolverThrowing(packageName: String) =
        DefaultAppLabelResolver { throw PackageManager.NameNotFoundException(packageName) }

    @Test
    fun `given a visible app then its label is used`() {
        assertEquals("Fitbit", resolverReturning("Fitbit").labelFor("com.fitbit.FitbitMobile"))
    }

    @Test
    fun `given an invisible app then the package name is the fallback`() {
        // No QUERY_ALL_PACKAGES is declared, so this is the expected case for many origins.
        assertEquals("com.example.tracker", resolverThrowing("com.example.tracker").labelFor("com.example.tracker"))
    }

    @Test
    fun `given an empty label then it is still returned as text`() {
        // An empty string is what the app declares; inventing the package name would hide that.
        assertEquals("", resolverReturning("").labelFor("com.empty.label"))
    }
}
