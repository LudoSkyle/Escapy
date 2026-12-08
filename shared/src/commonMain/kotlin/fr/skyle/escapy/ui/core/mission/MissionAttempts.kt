package fr.skyle.escapy.ui.core.mission

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.mission_attempts_left
import fr.skyle.escapy.resources.mission_last_attempt
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The attempts a player has left on a mission with a limit: a dot for each attempt, full while left,
 * and the count in words, which a screen reader reads. The last one is told apart.
 */
@Composable
fun MissionAttempts(
    maxAttempts: Int,
    attemptsLeft: Int,
    modifier: Modifier = Modifier,
) {
    val isLast = attemptsLeft == 1
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // A decoration: the text beside the dots says the count
        Row(horizontalArrangement = Arrangement.spacedBy(ESTheme.spacing.xs)) {
            repeat(maxAttempts) { index ->
                val isLeft = index < attemptsLeft
                val color = if (isLast) ESTheme.colors.error else ESTheme.colors.primary
                Spacer(
                    modifier = Modifier
                        .size(ATTEMPT_DOT_SIZE)
                        .then(
                            if (isLeft) {
                                Modifier.background(color = color, shape = CircleShape)
                            } else {
                                Modifier.border(width = 1.dp, color = ESTheme.colors.outline, shape = CircleShape)
                            },
                        ),
                )
            }
        }

        Spacer(modifier = Modifier.width(ESTheme.spacing.s))

        ESText(
            text = if (isLast) {
                stringResource(Res.string.mission_last_attempt)
            } else {
                pluralStringResource(Res.plurals.mission_attempts_left, attemptsLeft, attemptsLeft)
            },
            style = ESTheme.typography.bodySmall,
            color = if (isLast) ESTheme.colors.error else ESTheme.colors.textSecondary,
        )
    }
}

private val ATTEMPT_DOT_SIZE = 10.dp
