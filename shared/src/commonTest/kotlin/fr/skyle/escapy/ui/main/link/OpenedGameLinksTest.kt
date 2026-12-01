package fr.skyle.escapy.ui.main.link

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OpenedGameLinksTest {

    private val links = OpenedGameLinks()

    @Test
    fun `the link of a game keeps its code and another link is left alone`() {
        // When
        val other = links.open(url = "https://accounts.example.com/callback?code=xyz")
        val game = links.open(url = "https://escapy-6bbda.web.app/join/abc234")

        // Then
        assertFalse(other)
        assertTrue(game)
        assertEquals(expected = "ABC234", actual = links.joinCode.value)
    }

    @Test
    fun `a link of the scheme of the app is a link of a game`() {
        // When
        links.open(url = "escapy://join/ABC234")

        // Then
        assertEquals(expected = "ABC234", actual = links.joinCode.value)
    }

    @Test
    fun `a code joined is done with but a newer link stays`() {
        // Given
        links.open(url = "escapy://join/ABC234")

        // When
        links.consume(code = "ABC234")
        val consumed = links.joinCode.value
        links.open(url = "escapy://join/XYZ789")
        links.consume(code = "ABC234")

        // Then
        assertNull(consumed)
        assertEquals(expected = "XYZ789", actual = links.joinCode.value)
    }
}
