package fr.skyle.escapy.ui.core.game

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.core.card.ESCard
import fr.skyle.escapy.designsystem.core.card.ESCardDefaults
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.domain.model.GameSummary
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.game_players
import fr.skyle.escapy.resources.game_summary_master
import fr.skyle.escapy.resources.game_summary_player
import fr.skyle.escapy.ui.core.avatar.AvatarImage
import fr.skyle.escapy.ui.core.premium.numericDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A game of the user: who leads it, its title and where it is at a glance, then the user's role, its
 * duration and its players; a finished game tells its result and the day it ended instead of its
 * status. The whole card opens the game, and reads as one button.
 */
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ESTheme.spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The name under the title tells who leads it
            AvatarImage(
                avatarId = game.masterAvatarId,
                size = GAME_CELL_AVATAR_SIZE,
                contentDescription = null,
            )

            Spacer(modifier = Modifier.width(ESTheme.spacing.s))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ESText(
                        modifier = Modifier.weight(1f),
                        text = game.title,
                        style = ESTheme.typography.subtitle,
                    )

                    if (!isOver) {
                        Spacer(modifier = Modifier.width(ESTheme.spacing.xs))

                        GameStatusChip(status = game.status)
                    }
                }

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

                // Unknown for a game listed before the home screen showed them, or ended before its
                // history was kept
                val details = listOfNotNull(
                    game.result?.takeIf { isOver }?.let { result -> resultText(result = result) },
                    game.finishedAt?.takeIf { isOver }?.let { finishedAt -> numericDate(instant = finishedAt) },
                    game.durationMinutes?.let { minutes -> durationText(minutes = minutes) },
                    game.playerCount?.let { count -> pluralStringResource(Res.plurals.game_players, count, count) },
                )
                if (details.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(ESTheme.spacing.xxs))

                    ESText(
                        modifier = Modifier.fillMaxWidth(),
                        text = details.joinToString(" · "),
                        style = ESTheme.typography.caption,
                        color = ESTheme.colors.textSecondary,
                    )
                }
            }
        }
    }
}

private val GAME_CELL_AVATAR_SIZE = 48.dp
