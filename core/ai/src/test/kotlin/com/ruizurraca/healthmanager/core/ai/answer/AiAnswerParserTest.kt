package com.ruizurraca.healthmanager.core.ai.answer

import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.model.ai.AiComparison
import com.ruizurraca.healthmanager.core.model.ai.AiFinding
import com.ruizurraca.healthmanager.core.model.ai.AiImprovement
import com.ruizurraca.healthmanager.core.model.ai.AiPoint
import com.ruizurraca.healthmanager.core.model.ai.AiReportContent
import com.ruizurraca.healthmanager.core.model.ai.AiTopic
import org.junit.Test

class AiAnswerParserTest {
    private fun finding(
        topic: String = "sleep",
        comparison: String = "lower",
    ) = """{"topic":"$topic","title":"T","text":"Text {with} braces \"quoted\"","versusUsual":"$comparison"}"""

    private fun items(
        count: Int,
        item: String = """{"title":"W","text":"X","advice":"A"}""",
    ) = List(count) { item }.joinToString()

    private fun answer(
        findings: String = finding(),
        wentWell: String = "",
        toImprove: String = "",
        extra: String = "",
    ) = """{"headline":"H","assessment":"S","wentWell":[$wentWell],"toImprove":[$toImprove],""" +
        """"findings":[$findings]$extra}"""

    private val parsed = AiFinding(AiTopic.SLEEP, "T", "Text {with} braces \"quoted\"", AiComparison.LOWER)

    @Test
    fun `given an answer then every field is read`() {
        val text = answer(wentWell = items(1), toImprove = items(1), extra = ""","reference":"R","missing":"M","x":1""")

        assertThat(AiAnswerParser.parse(text))
            .isEqualTo(
                AiReportContent(
                    headline = "H",
                    assessment = "S",
                    wentWell = listOf(AiPoint("W", "X")),
                    toImprove = listOf(AiImprovement("W", "X", "A")),
                    findings = listOf(parsed),
                    reference = "R",
                    missing = "M",
                ),
            )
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
    fun `given nothing went well, nothing to improve and no findings then it is still a report`() {
        val content = AiAnswerParser.parse(answer(findings = ""))!!

        assertThat(content.wentWell).isEmpty()
        assertThat(content.toImprove).isEmpty()
        assertThat(content.findings).isEmpty()
    }

    @Test
    fun `given no headline or assessment or broken JSON or plain text then Unreadable`() {
        assertThat(AiAnswerParser.parse(answer().replace(""""H"""", """" """"))).isNull()
        assertThat(AiAnswerParser.parse(answer().replace(""""S"""", """" """"))).isNull()
        assertThat(AiAnswerParser.parse(answer().dropLast(2))).isNull()
        assertThat(AiAnswerParser.parse("You slept well.")).isNull()
    }

    @Test
    fun `given too many items then four findings and three of each other`() {
        val content =
            AiAnswerParser.parse(
                answer(findings = List(6) { finding() }.joinToString(), wentWell = items(5), toImprove = items(5)),
            )!!

        assertThat(content.findings).hasSize(4)
        assertThat(content.wentWell).hasSize(3)
        assertThat(content.toImprove).hasSize(3)
    }

    @Test
    fun `given an item without text then it is dropped`() {
        val content = AiAnswerParser.parse(answer(toImprove = """{"title":"W","advice":"A"}"""))!!

        assertThat(content.toImprove).isEmpty()
    }

    @Test
    fun `given an unknown topic or comparison then the safe value`() {
        val read = AiAnswerParser.parse(answer(finding("mood", "worse")))!!.findings.single()

        assertThat(read.topic).isEqualTo(AiTopic.ROUTINE)
        assertThat(read.versusUsual).isEqualTo(AiComparison.UNKNOWN)
    }
}
