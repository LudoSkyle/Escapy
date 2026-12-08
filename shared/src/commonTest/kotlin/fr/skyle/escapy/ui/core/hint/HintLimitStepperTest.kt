package fr.skyle.escapy.ui.core.hint

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HintLimitStepperTest {

    @Test
    fun `the limit goes from none to 1 then up to 20 and back down to none`() {
        assertEquals(expected = 1, actual = raiseHintLimit(limit = null))
        assertEquals(expected = 6, actual = raiseHintLimit(limit = 5))
        assertEquals(expected = 20, actual = raiseHintLimit(limit = 20))
        assertEquals(expected = 4, actual = lowerHintLimit(limit = 5))
        assertNull(lowerHintLimit(limit = 1))
        assertNull(lowerHintLimit(limit = null))
    }
}
