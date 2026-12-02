package fr.skyle.escapy.ui.core.game

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.ChatMessage
import fr.skyle.escapy.domain.model.StoryCharacter
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.character_signature
import fr.skyle.escapy.ui.core.avatar.AvatarImage
import org.jetbrains.compose.resources.stringResource

/** Who a message shows as written by: its author, or the character for one of the game master. */
data class MessageAuthor(
    val username: String,
    val avatarId: Int,
    val isCharacter: Boolean,
)

/**
 * The author a message of the game shows: the character of the scenario in place of the game master
 * ([masterId]), when the game has one; its author otherwise. The message itself keeps its real author.
 */
fun ChatMessage.shownAuthor(masterId: String?, character: StoryCharacter?): MessageAuthor =
    if (character != null && authorId == masterId) {
        MessageAuthor(username = character.name, avatarId = character.avatarId, isCharacter = true)
    } else {
        MessageAuthor(username = authorUsername, avatarId = authorAvatarId, isCharacter = false)
    }

/** The character of the scenario, with its avatar, who signs a hint or the epilogue, at [time] if given. */
@Composable
fun CharacterSignature(character: StoryCharacter, modifier: Modifier = Modifier, time: String? = null) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        // The name next to it tells who it is
        AvatarImage(avatarId = character.avatarId, size = 24.dp, contentDescription = null)

        Spacer(modifier = Modifier.width(ESTheme.spacing.xs))

        ESText(
            text = if (time.isNullOrEmpty()) character.name else stringResource(Res.string.character_signature, character.name, time),
            style = ESTheme.typography.caption,
            color = ESTheme.colors.textSecondary,
        )
    }
}
