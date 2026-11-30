package fr.skyle.escapy.ui.screen.play

import fr.skyle.escapy.ui.screen.play.ui.isTimerCollapsed
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TimerCollapseTest {

    @Test
    fun `a long content shrinks the timer once it scrolls`() {
        // Given a content 900 px longer than the screen, the timer 400 px grown and 100 px shrunk
        val atTop = isTimerCollapsed(isCollapsed = false, scrollValue = 0, maxScrollValue = 900, expandedHeight = 400, collapsedHeight = 100)

        // When it scrolls
        val scrolled = isTimerCollapsed(isCollapsed = false, scrollValue = 10, maxScrollValue = 900, expandedHeight = 400, collapsedHeight = 100)

        // Then
        assertFalse(atTop)
        assertTrue(scrolled)
    }

    @Test
    fun `a content that would fit with the timer shrunk never shrinks it`() {
        // Given a content 200 px longer than the screen, less than the 300 px the shrunk timer gives back
        val scrolled = isTimerCollapsed(isCollapsed = false, scrollValue = 10, maxScrollValue = 200, expandedHeight = 400, collapsedHeight = 100)

        // Then
        assertFalse(scrolled)
    }

    @Test
    fun `the timer grows again back at the top`() {
        // Given the timer shrunk, the content still scrolling 600 px
        val scrolled = isTimerCollapsed(isCollapsed = true, scrollValue = 50, maxScrollValue = 600, expandedHeight = 400, collapsedHeight = 100)

        // When the content is back at the top
        val atTop = isTimerCollapsed(isCollapsed = true, scrollValue = 0, maxScrollValue = 600, expandedHeight = 400, collapsedHeight = 100)

        // Then
        assertTrue(scrolled)
        assertFalse(atTop)
    }

    @Test
    fun `the timer stays shrunk while the content scrolls into what it gave back`() {
        // Given the timer shrunk: the content scrolls 300 px further than with the timer grown
        val shrunk = isTimerCollapsed(isCollapsed = true, scrollValue = 700, maxScrollValue = 1200, expandedHeight = 400, collapsedHeight = 100)

        // Then
        assertTrue(shrunk)
    }
}
