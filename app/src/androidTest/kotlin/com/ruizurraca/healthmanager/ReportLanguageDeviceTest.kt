package com.ruizurraca.healthmanager

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ruizurraca.healthmanager.core.ai.SystemLanguageDetector
import com.ruizurraca.healthmanager.core.domain.ai.ReportLanguageGuard
import com.ruizurraca.healthmanager.core.model.ai.AiImprovement
import com.ruizurraca.healthmanager.core.model.ai.AiLanguage
import com.ruizurraca.healthmanager.core.model.ai.AiPoint
import com.ruizurraca.healthmanager.core.model.ai.AiReportContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** The guard with the platform's real detector (P19-36). Short, invented reports, in the words reports use. */
@RunWith(AndroidJUnit4::class)
class ReportLanguageDeviceTest {
    private val guard =
        ReportLanguageGuard(
            SystemLanguageDetector(InstrumentationRegistry.getInstrumentation().targetContext, Dispatchers.IO),
        )

    private val reports =
        mapOf(
            "es" to
                report(
                    "Has dormido menos que de costumbre",
                    "Anoche dormiste 5 h 52 min. Te acostaste más tarde y puede que hoy notes algo de cansancio.",
                    "Hora de levantarte",
                    "Te levantaste a la hora de siempre.",
                    "Intenta acostarte sobre las 23:25 esta noche.",
                ),
            "en" to
                report(
                    "You slept less than usual",
                    "Last night you slept 5 h 52 min. You went to bed later and may feel a bit tired today.",
                    "Wake-up time",
                    "You got up at your usual time.",
                    "Try to be in bed by 23:25 tonight.",
                ),
            "fr" to
                report(
                    "Vous avez moins dormi que d'habitude",
                    "Cette nuit, vous avez dormi 5 h 52 min. Vous vous êtes couché plus tard que d'habitude.",
                    "Heure du réveil",
                    "Vous vous êtes levé à la même heure que d'habitude.",
                    "Essayez de vous coucher vers 23:25 ce soir.",
                ),
            "de" to
                report(
                    "Du hast weniger als sonst geschlafen",
                    "Letzte Nacht hast du 5 h 52 min geschlafen. Du bist später als gewöhnlich ins Bett gegangen.",
                    "Aufstehzeit",
                    "Du bist zur gewohnten Zeit aufgestanden.",
                    "Versuche, heute Abend gegen 23:25 ins Bett zu gehen.",
                ),
        )

    @Test
    fun each_report_is_accepted_for_its_language_and_for_no_other() =
        runBlocking {
            val wrong =
                reports.flatMap { (written, content) ->
                    reports.keys.mapNotNull { wanted ->
                        val accepted = guard.accepts(content, AiLanguage(wanted, wanted, wanted))
                        "$written as $wanted: $accepted".takeIf { accepted != (written == wanted) }
                    }
                }

            assertEquals(emptyList<String>(), wrong)
        }

    private fun report(
        headline: String,
        assessment: String,
        title: String,
        text: String,
        advice: String,
    ) = AiReportContent(
        headline,
        text,
        assessment,
        listOf(AiPoint(title, text)),
        listOf(AiImprovement(title, text, advice)),
        emptyList(),
        null,
        null,
    )
}
