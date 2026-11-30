package fr.skyle.escapy.domain.validation

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HintRulesTest {

    @Test
    fun `a hint has 1 to 1000 characters once trimmed and an emoji counts once as on the server`() {
        assertTrue(HintRules.isValidText("Regardez sous le tapis"))
        assertFalse(HintRules.isValidText("  \n "))
        assertTrue(HintRules.isValidText("x".repeat(1000)))
        assertFalse(HintRules.isValidText("x".repeat(1001)))
        assertTrue(HintRules.isValidText("🔑".repeat(1000)))
    }
}
