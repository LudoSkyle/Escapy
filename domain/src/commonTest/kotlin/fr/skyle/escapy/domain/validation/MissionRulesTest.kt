package fr.skyle.escapy.domain.validation

import fr.skyle.escapy.domain.model.MissionDraft
import fr.skyle.escapy.domain.model.MissionTrigger
import fr.skyle.escapy.domain.model.MissionType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MissionRulesTest {

    private val code = MissionDraft(
        missionId = null,
        title = "Le coffre",
        statement = "",
        type = MissionType.CODE,
        answers = listOf("0427"),
        trigger = MissionTrigger.OnStart,
        isFinal = false,
    )

    @Test
    fun `a code has 3 to 6 digits and every code of a mission has the same length`() {
        assertTrue(MissionRules.isValid(code))
        assertTrue(MissionRules.isValid(code.copy(answers = listOf("0427", "1234"))))
        assertFalse(MissionRules.isValid(code.copy(answers = listOf("12"))))
        assertTrue(MissionRules.isValid(code.copy(answers = listOf("123456"))))
        assertFalse(MissionRules.isValid(code.copy(answers = listOf("1234567"))))
        assertFalse(MissionRules.isValid(code.copy(answers = listOf("0427", "123"))))
        assertFalse(MissionRules.isValid(code.copy(answers = listOf("04a7"))))
    }

    @Test
    fun `a mission has a title and at least one answer`() {
        assertFalse(MissionRules.isValid(code.copy(title = "  ")))
        assertFalse(MissionRules.isValid(code.copy(answers = listOf(" "))))
        assertFalse(MissionRules.isValid(code.copy(type = MissionType.TEXT, answers = listOf("!!!"))))
        assertTrue(MissionRules.isValid(code.copy(type = MissionType.TEXT, answers = listOf("Lumière"))))
    }

    @Test
    fun `a chat trigger has 1 to 10 keywords of 50 characters at most with a letter or a digit`() {
        assertTrue(MissionRules.isValid(code.copy(trigger = MissionTrigger.ChatKeyword(keywords = listOf("escalier", " ")))))
        assertFalse(MissionRules.isValid(code.copy(trigger = MissionTrigger.ChatKeyword(keywords = listOf(" ")))))
        assertFalse(MissionRules.isValid(code.copy(trigger = MissionTrigger.ChatKeyword(keywords = listOf("?!")))))
        assertFalse(MissionRules.isValid(code.copy(trigger = MissionTrigger.ChatKeyword(keywords = listOf("x".repeat(51))))))
        assertFalse(MissionRules.isValid(code.copy(trigger = MissionTrigger.ChatKeyword(keywords = (1..11).map { index -> "mot$index" }))))
    }

    @Test
    fun `the answers are sent trimmed without the empty ones nor twice the same`() {
        assertEquals(expected = listOf("clé", "Clé"), actual = MissionRules.cleanAnswers(listOf(" clé ", "", "clé", "Clé")))
    }
}
