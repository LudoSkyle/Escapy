package fr.skyle.escapy.ui.core.hint

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.runComposeUiTest
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.test.ComposeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
internal class TypedTextTest : ComposeTest() {

    @Test
    fun `a short text is typed at a typing pace and a long one in the same total time`() {
        assertEquals(expected = 45L, actual = letterDelayMs("Sous le tapis"))
        assertEquals(expected = 10L, actual = letterDelayMs("x".repeat(250)))
        assertEquals(expected = 8L, actual = letterDelayMs("x".repeat(1000)))
    }

    @Test
    fun `an emoji is never cut in half`() {
        val text = "A🔑B"
        assertEquals(expected = 1, actual = nextTypedLength(text = text, shown = 0))
        assertEquals(expected = 3, actual = nextTypedLength(text = text, shown = 1))
        assertEquals(expected = 4, actual = nextTypedLength(text = text, shown = 3))
    }

    @Test
    fun `a typed text reads whole to a screen reader and tells once typed`() = runComposeUiTest {
        // Given
        var typed = false
        mainClock.autoAdvance = false
        setContent {
            ESTheme {
                TypedText(text = "Sous le tapis", isTyping = true, style = ESTheme.typography.body, onTyped = { typed = true })
            }
        }

        // When
        mainClock.advanceTimeBy(5_000)

        // Then
        onNode(hasText("Sous le tapis")).assertExists()
        assertTrue(typed)
    }
}
