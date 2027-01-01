package com.ruizurraca.healthmanager.core.ai.answer

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.model.ai.AiAction
import com.ruizurraca.healthmanager.core.model.ai.AiComparison
import com.ruizurraca.healthmanager.core.model.ai.AiFinding
import com.ruizurraca.healthmanager.core.model.ai.AiReportContent
import com.ruizurraca.healthmanager.core.model.ai.AiTone
import com.ruizurraca.healthmanager.core.model.ai.AiTopic
import org.junit.Test

class AiAnswerParserTest {
    private fun finding(
        topic: String = "sleep",
        tone: String = "improve",
        comparison: String = "lower",
    ) =
        """{"topic":"$topic","title":"T","text":"Text {with} braces \"quoted\"","versusUsual":"$comparison","tone":"$tone"}"""

    private fun answer(
        vararg findings: String = arrayOf(finding()),
        extra: String = "",
    ) = """{"headline":"H","summary":"S","findings":[${findings.joinToString()}],"actions":[]$extra}"""

    private val parsed =
        AiFinding(AiTopic.SLEEP, "T", "Text {with} braces \"quoted\"", AiComparison.LOWER, AiTone.IMPROVE)

    @Test
    fun `given an answer then every field is read`() {
        val text =
            answer(extra = ""","reference":"R","missing":"M","unknown":1""")
                .replace(""""actions":[]""", """"actions":[{"title":"A","detail":"D"}]""")

        assertThat(AiAnswerParser.parse(text))
            .isEqualTo(AiReportContent("H", "S", listOf(parsed), listOf(AiAction("A", "D")), "R", "M"))
    }

    @Test
    fun `given fenced JSON then it parses`() {
        assertThat(AiAnswerParser.parse("```json\n${answer()}\n```")).isNotNull()
    }

    @Test
    fun `given text around the object then it parses`() {
        assertThat(AiAnswerParser.parse("Sure {ok}. ${answer()} Anything else? }")).isNotNull()
    }

    @Test
    fun `given null or blank optional fields then they are absent`() {
        val content = AiAnswerParser.parse(answer(extra = ""","reference":null,"missing":" """"))!!

        assertThat(content.reference).isNull()
        assertThat(content.missing).isNull()
    }

    @Test
    fun `given no findings then Unreadable`() {
        assertThat(AiAnswerParser.parse(answer(findings = emptyArray()))).isNull()
    }

    @Test
    fun `given no headline or broken JSON or plain text then Unreadable`() {
        assertThat(AiAnswerParser.parse(answer().replace(""""H"""", """" """"))).isNull()
        assertThat(AiAnswerParser.parse(answer().dropLast(2))).isNull()
        assertThat(AiAnswerParser.parse("You slept well.")).isNull()
    }

    @Test
    fun `given six findings then four`() {
        val six = Array(6) { finding() }

        assertThat(AiAnswerParser.parse(answer(findings = six))!!.findings).hasSize(4)
    }

    @Test
    fun `given five actions then three`() {
        val actions = List(5) { """{"title":"A","detail":"D"}""" }.joinToString()
        val text = answer().replace(""""actions":[]""", """"actions":[$actions]""")

        assertThat(AiAnswerParser.parse(text)!!.actions).hasSize(3)
    }

    @Test
    fun `given a heart-rate, weight or calories finding marked improve then neutral`() {
        val text = answer(finding("heart_rate"), finding("weight"), finding("calories", "positive"))

        assertThat(AiAnswerParser.parse(text)!!.findings.map { it.tone })
            .containsExactly(AiTone.NEUTRAL, AiTone.NEUTRAL, AiTone.NEUTRAL)
    }

    @Test
    fun `given an unknown topic, tone or comparison then the safe value`() {
        val read = AiAnswerParser.parse(answer(finding("mood", "bad", "worse")))!!.findings.single()

        assertThat(read.topic).isEqualTo(AiTopic.ROUTINE)
        assertThat(read.tone).isEqualTo(AiTone.NEUTRAL)
        assertThat(read.versusUsual).isEqualTo(AiComparison.UNKNOWN)
    }
}
