package com.ruizurraca.healthmanager

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.xmlpull.v1.XmlPullParser
import kotlin.test.assertEquals

/**
 * ADR-010: the database and the settings file must not leave the device through either backup or
 * device transfer. The test reads the real XML the manifest points at, so a rule deleted from the
 * resource fails here rather than silently shipping.
 */
@RunWith(RobolectricTestRunner::class)
class BackupRulesTest {
    /**
     * Read with Android's own resource parser: the resource is compiled to UTF-16, so a plain DOM
     * parse of the raw stream fails on the encoding rather than on the rules.
     */
    private fun exclusions(section: String): Set<String> =
        ApplicationProvider
            .getApplicationContext<Context>()
            .resources
            .getXml(R.xml.data_extraction_rules)
            .let { parser -> readSection(parser, section) }

    /**
     * Reads the parser to the end, keeping only the `exclude` elements of [section]. Two flat passes
     * (start tags, end tags) keep the nesting shallow enough for detekt without a helper that hides
     * where a rule is read.
     */
    private fun readSection(
        parser: XmlPullParser,
        section: String,
    ): Set<String> {
        val rules = mutableSetOf<String>()
        var depth = 0
        var sectionDepth = -1
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            when (parser.eventType) {
                XmlPullParser.START_TAG -> {
                    depth++
                    if (parser.name == section) sectionDepth = depth
                    if (sectionDepth != -1 && parser.name == "exclude") rules += exclusionOf(parser)
                }

                XmlPullParser.END_TAG -> {
                    if (depth == sectionDepth) sectionDepth = -1
                    depth--
                }
            }
        }
        return rules
    }

    private fun exclusionOf(parser: XmlPullParser): String =
        parser.getAttributeValue(null, "domain") + ":" + parser.getAttributeValue(null, "path")

    @Test
    fun `given cloud backup then the database, preferences and datastore are excluded`() {
        assertEquals(EXPECTED, exclusions("cloud-backup"))
    }

    @Test
    fun `given device transfer then the same three domains are excluded`() {
        // A new phone must not inherit an unencrypted copy either: both sections carry every rule.
        assertEquals(EXPECTED, exclusions("device-transfer"))
    }

    @Test
    fun `given the rules then no unrelated domain is excluded`() {
        // Over-excluding would silently drop files the app needs after a restore.
        assertEquals(
            setOf("database", "sharedpref", "file"),
            exclusions("cloud-backup")
                .map {
                    it.substringBefore(':')
                }.toSet(),
        )
    }

    private companion object {
        val EXPECTED = setOf("database:.", "sharedpref:.", "file:datastore")
    }
}
