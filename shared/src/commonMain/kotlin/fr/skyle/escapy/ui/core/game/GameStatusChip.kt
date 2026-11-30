package fr.skyle.escapy.ui.core.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.GameStatus

/**
 * Where a game is, in a pill read at a glance: a game running in the accent color, the one that
 * calls for the user; paused, the accent as a text; waiting, quiet; over, outlined only.
 */
@Composable
fun GameStatusChip(status: GameStatus, modifier: Modifier = Modifier) {
    val container = when (status) {
        GameStatus.RUNNING -> ESTheme.colors.primary
        GameStatus.PAUSED, GameStatus.WAITING -> ESTheme.colors.surfaceHighest
        GameStatus.FINISHED -> Color.Transparent
    }
    val content = when (status) {
        GameStatus.RUNNING -> ESTheme.colors.onPrimary
        GameStatus.PAUSED -> ESTheme.colors.primary
        GameStatus.WAITING -> ESTheme.colors.textPrimary
        GameStatus.FINISHED -> ESTheme.colors.textSecondary
    }
    ESText(
        modifier = modifier
            .background(color = container, shape = ESTheme.shapes.full)
            .then(
                if (status == GameStatus.FINISHED) {
                    Modifier.border(width = 1.dp, color = ESTheme.colors.outline, shape = ESTheme.shapes.full)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = ESTheme.spacing.s, vertical = ESTheme.spacing.xxs),
        text = gameStatusText(status = status),
        style = ESTheme.typography.caption,
        color = content,
    )
}

@Preview
@Composable
private fun PreviewGameStatusChip() {
    ESTheme {
        Column {
            GameStatus.entries.forEach { status -> GameStatusChip(status = status) }
        }
    }
}
