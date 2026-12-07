package fr.skyle.escapy.ui.core.game

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.core.card.ESCard
import fr.skyle.escapy.designsystem.core.card.ESCardDefaults
import fr.skyle.escapy.designsystem.core.icon.ESIcon
import fr.skyle.escapy.designsystem.core.icon.ESIconDefaults
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.GameResult
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.domain.model.GameSummary
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.game_players
import fr.skyle.escapy.resources.game_summary_master
import fr.skyle.escapy.resources.game_summary_player
import fr.skyle.escapy.resources.ic_group
import fr.skyle.escapy.resources.ic_schedule
import fr.skyle.escapy.ui.core.avatar.AvatarImage
import fr.skyle.escapy.ui.core.premium.numericDate
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A game of the user: who leads it, its title and the user's role, then on a line of its own where it
 * is (its status, or for a finished game its result and the day it ended), its duration and its
 * players. The whole card opens the game, and reads as one button.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameCell(game: GameSummary, onClick: () -> Unit) {
    val isOver = game.status == GameStatus.FINISHED
    ESCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ESTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onClick),
        style = ESCardDefaults.Style.STANDARD,
    ) {
        Column(modifier = Modifier.padding(ESTheme.spacing.m)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // The name under the title tells who leads it
                AvatarImage(
                    avatarId = game.masterAvatarId,
                    size = GAME_CELL_AVATAR_SIZE,
                    contentDescription = null,
                )

                Spacer(modifier = Modifier.width(ESTheme.spacing.s))

                Column(modifier = Modifier.weight(1f)) {
                    ESText(
                        modifier = Modifier.fillMaxWidth(),
                        text = game.title,
                        style = ESTheme.typography.subtitle,
                    )

                    Spacer(modifier = Modifier.height(ESTheme.spacing.xxs))

                    ESText(
                        modifier = Modifier.fillMaxWidth(),
                        text = if (game.isMaster) {
                            stringResource(Res.string.game_summary_master)
                        } else {
                            stringResource(Res.string.game_summary_player, memberName(username = game.masterUsername))
                        },
                        style = ESTheme.typography.bodySmall,
                        color = ESTheme.colors.textSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(ESTheme.spacing.s))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ESTheme.spacing.m),
                verticalArrangement = Arrangement.spacedBy(ESTheme.spacing.xxs),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                // Unknown for a game ended before its history was kept
                val result = game.result
                if (!isOver) {
                    ESText(
                        text = gameStatusText(status = game.status),
                        style = ESTheme.typography.caption,
                        color = statusColor(status = game.status),
                    )
                } else if (result != null) {
                    ESText(
                        text = resultText(result = result),
                        style = ESTheme.typography.caption,
                        color = resultColor(result = result),
                    )
                }

                game.finishedAt?.takeIf { isOver }?.let { finishedAt ->
                    ESText(
                        text = numericDate(instant = finishedAt),
                        style = ESTheme.typography.caption,
                        color = ESTheme.colors.textSecondary,
                    )
                }

                // Unknown for a game listed before the home screen showed them
                game.durationMinutes?.let { minutes ->
                    val duration = durationText(minutes = minutes)
                    GameFact(icon = painterResource(Res.drawable.ic_schedule), text = duration, description = duration)
                }

                game.playerCount?.let { count ->
                    GameFact(
                        icon = painterResource(Res.drawable.ic_group),
                        text = count.toString(),
                        description = pluralStringResource(Res.plurals.game_players, count, count),
                    )
                }
            }
        }
    }
}

/** A fact of a game shown by an icon and a short value, read as its [description]. */
@Composable
private fun GameFact(icon: Painter, text: String, description: String) {
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ESIcon(
            painter = icon,
            contentDescription = null,
            size = ESIconDefaults.Size.SMALL,
            tint = ESTheme.colors.textSecondary,
        )

        Spacer(modifier = Modifier.width(ESTheme.spacing.xxs))

        ESText(
            text = text,
            style = ESTheme.typography.caption,
            color = ESTheme.colors.textSecondary,
        )
    }
}

// The amber for a game being played, as the timer it runs
@Composable
private fun statusColor(status: GameStatus): Color =
    when (status) {
        GameStatus.RUNNING -> ESTheme.colors.primary
        GameStatus.PAUSED -> ESTheme.colors.textPrimary
        GameStatus.WAITING, GameStatus.FINISHED -> ESTheme.colors.textSecondary
    }

@Composable
private fun resultColor(result: GameResult): Color =
    when (result) {
        GameResult.WON -> ESTheme.colors.success
        GameResult.TIME_UP -> ESTheme.colors.textPrimary
        GameResult.LOST -> ESTheme.colors.error
    }

private val GAME_CELL_AVATAR_SIZE = 48.dp
