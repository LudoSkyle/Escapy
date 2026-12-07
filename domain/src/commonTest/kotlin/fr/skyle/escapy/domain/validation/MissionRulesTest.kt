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
    fun `a limit of attempts is 1 to 10 and only a mission neither final nor QR sends one`() {
        assertTrue(MissionRules.isValid(code.copy(maxAttempts = 1)))
        assertTrue(MissionRules.isValid(code.copy(maxAttempts = 10)))
        assertFalse(MissionRules.isValid(code.copy(maxAttempts = 11)))
        assertFalse(MissionRules.isValid(code.copy(maxAttempts = 0)))
        assertEquals(expected = 3, actual = MissionRules.maxAttemptsOf(code.copy(maxAttempts = 3)))
        assertEquals(expected = null, actual = MissionRules.maxAttemptsOf(code.copy(maxAttempts = 3, isFinal = true)))
        assertEquals(expected = null, actual = MissionRules.maxAttemptsOf(code.copy(maxAttempts = 3, type = MissionType.QR)))
        // Kept aside on a final mission, the limit is never sent: it cannot break the mission
        assertTrue(MissionRules.isValid(code.copy(maxAttempts = 11, isFinal = true)))
    }

    @Test
    fun `the limit of attempts steps from none to 10 and back`() {
        assertEquals(expected = 1, actual = MissionRules.raiseMaxAttempts(null))
        assertEquals(expected = 10, actual = MissionRules.raiseMaxAttempts(10))
        assertEquals(expected = null, actual = MissionRules.lowerMaxAttempts(1))
        assertEquals(expected = 4, actual = MissionRules.lowerMaxAttempts(5))
        assertEquals(expected = null, actual = MissionRules.lowerMaxAttempts(null))
    }

    @Test
    fun `a QR mission has no answer to write and sends none`() {
        val qr = code.copy(type = MissionType.QR, answers = listOf("0427", " "))
        assertTrue(MissionRules.isValid(qr))
        assertTrue(MissionRules.isValid(qr.copy(answers = emptyList(), trigger = MissionTrigger.QrScan)))
        assertEquals(expected = emptyList(), actual = MissionRules.answersOf(qr))
        assertEquals(expected = listOf("0427"), actual = MissionRules.answersOf(code.copy(answers = listOf(" 0427 "))))
    }

    @Test
    fun `a type or a trigger of a newer version is never sent`() {
        assertFalse(MissionRules.isValid(code.copy(type = MissionType.UNKNOWN)))
        assertFalse(MissionRules.isValid(code.copy(trigger = MissionTrigger.Unknown)))
    }

    @Test
    fun `the answers are sent trimmed without the empty ones nor twice the same`() {
        assertEquals(expected = listOf("clé", "Clé"), actual = MissionRules.cleanAnswers(listOf(" clé ", "", "clé", "Clé")))
    }
}
