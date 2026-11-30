package fr.skyle.escapy.ui.screen.play.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Whether the timer of the game screen is shrunk to a line, as the content under it scrolls (see
 * [isTimerCollapsed]). The heights of the timer, grown and shrunk, are measured as each shows.
 */
@Stable
internal class TimerCollapse(private val scrollState: ScrollState) {

    // 0 until measured
    var expandedHeight by mutableIntStateOf(0)
    var collapsedHeight by mutableIntStateOf(0)

    var isCollapsed by mutableStateOf(false)
        private set

    fun update() {
        isCollapsed = isTimerCollapsed(
            isCollapsed = isCollapsed,
            scrollValue = scrollState.value,
            maxScrollValue = scrollState.maxValue,
            expandedHeight = expandedHeight,
            collapsedHeight = collapsedHeight,
        )
    }
}

/**
 * Whether the timer shrinks to a line: once the content scrolls, when the content is long enough to
 * scroll still with the timer shrunk. Shorter, the timer would shrink, the content would fit, the
 * scroll would go back to the top and the timer would grow again, and so on. [maxScrollValue] is
 * read with the timer as it is now ([isCollapsed]); a height not measured yet is 0, which asks for a
 * longer content.
 */
internal fun isTimerCollapsed(
    isCollapsed: Boolean,
    scrollValue: Int,
    maxScrollValue: Int,
    expandedHeight: Int,
    collapsedHeight: Int,
): Boolean {
    val difference = expandedHeight - collapsedHeight
    // How far the content would scroll with the timer grown
    val expandedOverflow = if (isCollapsed) maxScrollValue + difference else maxScrollValue
    return scrollValue > 0 && expandedOverflow > difference
}
