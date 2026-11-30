package fr.skyle.escapy.ui.core.game

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import fr.skyle.escapy.designsystem.core.divider.ESDivider
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.GameMember
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.waiting_room_master
import fr.skyle.escapy.resources.waiting_room_players
import org.jetbrains.compose.resources.stringResource

/**
 * The members of a game, the game master then the players, as plain rows on the background: a card
 * is kept for what the user handles (a mission, a hint). [onKickClicked] lets the game master
 * exclude a player. Without a player, [noPlayersText] stands for them, or the players are not shown.
 */
@Composable
fun GameMembers(
    master: GameMember,
    players: List<GameMember>,
    noPlayersText: String?,
    modifier: Modifier = Modifier,
    onKickClicked: ((GameMember) -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        ESText(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.waiting_room_master),
            style = ESTheme.typography.subtitle,
        )

        Spacer(modifier = Modifier.height(ESTheme.spacing.xs))

        GameMemberRow(member = master)

        if (players.isNotEmpty() || noPlayersText != null) {
            Spacer(modifier = Modifier.height(ESTheme.spacing.l))

            ESText(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.waiting_room_players),
                style = ESTheme.typography.subtitle,
            )

            Spacer(modifier = Modifier.height(ESTheme.spacing.xs))
        }

        if (players.isEmpty()) {
            if (noPlayersText != null) {
                ESText(
                    modifier = Modifier.fillMaxWidth(),
                    text = noPlayersText,
                    style = ESTheme.typography.body,
                    color = ESTheme.colors.textSecondary,
                )
            }
        } else {
            players.forEachIndexed { index, player ->
                if (index > 0) {
                    ESDivider()
                }

                GameMemberRow(
                    member = player,
                    onKickClicked = onKickClicked?.let { kick -> { kick(player) } },
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewGameMembers() {
    ESTheme {
        GameMembers(
            master = GameMember(userId = "master", username = "Maître", avatarId = 3, isCurrentUser = true),
            players = listOf(
                GameMember(userId = "a", username = "Joueuse", avatarId = 8, isCurrentUser = false),
                GameMember(userId = "b", username = "Énigme", avatarId = 12, isCurrentUser = false),
            ),
            noPlayersText = null,
            onKickClicked = {},
        )
    }
}
