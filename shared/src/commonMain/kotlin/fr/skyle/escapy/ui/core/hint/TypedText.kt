package fr.skyle.escapy.ui.core.hint

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import fr.skyle.escapy.designsystem.core.text.ESText
import kotlinx.coroutines.delay

/** The time a text takes to be typed, whatever its length, and the bounds of one letter. */
private const val TYPING_TOTAL_MS = 2_500L
private const val LETTER_MIN_MS = 8L
private const val LETTER_MAX_MS = 45L

/** The delay between two letters of [text]: a short text at a typing pace, a long one in the same total time. */
internal fun letterDelayMs(text: String): Long =
    if (text.isEmpty()) 0L else (TYPING_TOTAL_MS / text.length).coerceIn(LETTER_MIN_MS, LETTER_MAX_MS)

/** The length shown after one more letter, never cutting a character drawn with two Chars (an emoji). */
internal fun nextTypedLength(text: String, shown: Int): Int {
    val next = shown + 1
    return if (next < text.length && text[next - 1].isHighSurrogate()) next + 1 else next.coerceAtMost(text.length)
}

/**
 * A text typed letter by letter while [isTyping], then whole ([onTyped] once done). The whole text
 * takes its place from the first letter, invisible, so that the card does not grow line by line; a
 * screen reader reads it whole at once.
 */
@Composable
fun TypedText(
    text: String,
    isTyping: Boolean,
    style: TextStyle,
    onTyped: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var shown by remember(text, isTyping) { mutableIntStateOf(if (isTyping) 0 else text.length) }
    val currentOnTyped by rememberUpdatedState(onTyped)
    LaunchedEffect(text, isTyping) {
        if (!isTyping) return@LaunchedEffect
        val letterDelay = letterDelayMs(text)
        while (shown < text.length) {
            delay(letterDelay)
            shown = nextTypedLength(text = text, shown = shown)
        }
        currentOnTyped()
    }
    Box(modifier = modifier.clearAndSetSemantics { this.text = AnnotatedString(text) }) {
        ESText(text = text, style = style, color = Color.Transparent)
        ESText(text = text.take(shown), style = style)
    }
}
