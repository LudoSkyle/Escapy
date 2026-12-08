package fr.skyle.escapy.ui.core.hint

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.card.ESCard
import fr.skyle.escapy.designsystem.core.card.ESCardDefaults
import fr.skyle.escapy.designsystem.core.iconbutton.ESIconButton
import fr.skyle.escapy.designsystem.core.iconbutton.ESIconButtonDefaults
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicator
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicatorDefaults
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.Hint
import fr.skyle.escapy.domain.model.StoryCharacter
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_remove_hint
import fr.skyle.escapy.resources.action_send_hint
import fr.skyle.escapy.resources.hint_counter
import fr.skyle.escapy.resources.hint_limit_reached
import fr.skyle.escapy.resources.hints_empty_master
import fr.skyle.escapy.resources.hints_empty_player
import fr.skyle.escapy.resources.hints_title
import fr.skyle.escapy.resources.ic_close
import fr.skyle.escapy.ui.core.game.CharacterSignature
import fr.skyle.escapy.ui.core.journal.timeOfDay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The hints of a game, the newest first: every member reads them; the game master sends one while
 * the game is played ([canSend]) and removes one sent by mistake.
 */
@Composable
fun HintsSection(
    hints: List<Hint>?,
    isMaster: Boolean,
    canSend: Boolean,
    // The hint being removed, if any
    deletingHintId: String?,
    // The images read, by hint, and the hints whose image failed
    hintImages: Map<String, ByteArray>,
    failedHintImageIds: Set<String>,
    onSendHintClicked: () -> Unit,
    onDeleteHintClicked: (hintId: String) -> Unit,
    onHintImageClicked: (hintId: String) -> Unit,
    onHintImageRetried: (hintId: String) -> Unit,
    modifier: Modifier = Modifier,
    // The hints the game may send at most, null for none, and those it sent: every member sees them
    hintLimit: Int? = null,
    sentHintCount: Int = 0,
    // For a player: the hints just arrived, typed letter by letter, each told once typed
    typedHintIds: Set<String> = emptySet(),
    onHintTyped: (hintId: String) -> Unit = {},
    // The character of the scenario, who signs the hints, if any
    character: StoryCharacter? = null,
) {
    val isLimitReached = hintLimit != null && sentHintCount >= hintLimit
    Column(modifier = modifier.fillMaxWidth()) {
        ESText(
            text = stringResource(Res.string.hints_title),
            style = ESTheme.typography.subtitle,
        )

        if (hintLimit != null) {
            ESText(
                modifier = Modifier.padding(top = ESTheme.spacing.xxs),
                text = stringResource(Res.string.hint_counter, sentHintCount, hintLimit),
                style = ESTheme.typography.bodySmall,
                color = ESTheme.colors.textSecondary,
            )
        }

        Spacer(modifier = Modifier.height(ESTheme.spacing.s))

        // Above the hints sent, which pile up: the main action of the game master while the game is
        // played
        if (isMaster && canSend) {
            ESButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.action_send_hint),
                onClick = onSendHintClicked,
                style = ESButtonDefaults.Style.PRIMARY,
                size = ESButtonDefaults.Size.LARGE,
            )

            // Told before the touch too, which tells it again
            if (isLimitReached) {
                ESText(
                    modifier = Modifier.padding(top = ESTheme.spacing.xs),
                    text = stringResource(Res.string.hint_limit_reached),
                    style = ESTheme.typography.bodySmall,
                    color = ESTheme.colors.textSecondary,
                )
            }

            Spacer(modifier = Modifier.height(ESTheme.spacing.m))
        }

        when {
            hints == null -> ESProgressIndicator(
                style = ESProgressIndicatorDefaults.Style.PRIMARY,
                size = ESProgressIndicatorDefaults.Size.SMALL,
            )

            hints.isEmpty() -> ESText(
                text = stringResource(if (isMaster) Res.string.hints_empty_master else Res.string.hints_empty_player),
                style = ESTheme.typography.body,
                color = ESTheme.colors.textSecondary,
            )

            else -> Column(verticalArrangement = Arrangement.spacedBy(ESTheme.spacing.s)) {
                hints.forEach { hint ->
                    HintCard(
                        hint = hint,
                        image = hintImages[hint.id],
                        isImageFailed = hint.id in failedHintImageIds,
                        isDeleting = deletingHintId == hint.id,
                        isTyping = hint.id in typedHintIds,
                        onTyped = { onHintTyped(hint.id) },
                        onDeleteClicked = if (isMaster) ({ onDeleteHintClicked(hint.id) }) else null,
                        onImageClicked = { onHintImageClicked(hint.id) },
                        onImageRetried = { onHintImageRetried(hint.id) },
                        character = character,
                    )
                }
            }
        }

    }
}

@Composable
private fun HintCard(
    hint: Hint,
    image: ByteArray?,
    isImageFailed: Boolean,
    isDeleting: Boolean,
    onDeleteClicked: (() -> Unit)?,
    onImageClicked: () -> Unit,
    onImageRetried: () -> Unit,
    isTyping: Boolean = false,
    onTyped: () -> Unit = {},
    character: StoryCharacter? = null,
) {
    ESCard(
        modifier = Modifier.fillMaxWidth(),
        style = ESCardDefaults.Style.STANDARD,
    ) {
        Row(
            modifier = Modifier.padding(start = ESTheme.spacing.m, top = ESTheme.spacing.s, bottom = ESTheme.spacing.m),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = ESTheme.spacing.xs, end = if (onDeleteClicked == null) ESTheme.spacing.m else 0.dp),
            ) {
                val time = hint.sentAtMs?.let { sentAtMs -> timeOfDay(atMs = sentAtMs, withSeconds = false) }.orEmpty()
                if (character != null) {
                    CharacterSignature(character = character, time = time)
                } else {
                    ESText(
                        text = time,
                        style = ESTheme.typography.caption,
                        color = ESTheme.colors.textSecondary,
                    )
                }
                if (hint.imagePath != null) {
                    HintImage(
                        modifier = Modifier.padding(top = ESTheme.spacing.xs),
                        jpeg = image,
                        isFailed = isImageFailed,
                        onClick = onImageClicked,
                        onRetryClicked = onImageRetried,
                    )
                }
                // The caption of an image may be empty
                if (hint.text.isNotEmpty()) {
                    TypedText(
                        modifier = Modifier.padding(top = if (hint.imagePath != null) ESTheme.spacing.xs else 0.dp),
                        text = hint.text,
                        isTyping = isTyping,
                        style = ESTheme.typography.body,
                        onTyped = onTyped,
                    )
                }
            }
            if (onDeleteClicked != null) {
                if (isDeleting) {
                    ESProgressIndicator(
                        modifier = Modifier.padding(ESTheme.spacing.m),
                        style = ESProgressIndicatorDefaults.Style.PRIMARY,
                        size = ESProgressIndicatorDefaults.Size.SMALL,
                    )
                } else {
                    ESIconButton(
                        icon = painterResource(Res.drawable.ic_close),
                        contentDescription = stringResource(Res.string.action_remove_hint),
                        onClick = onDeleteClicked,
                        style = ESIconButtonDefaults.Style.STANDARD,
                        size = ESIconButtonDefaults.Size.MEDIUM,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewHintsSectionForTheGameMaster() {
    ESTheme {
        HintsSection(
            hints = listOf(Hint(id = "carpet", text = "Regardez sous le tapis, côté fenêtre.", imagePath = null, sentAtMs = 1_764_000_000_000L)),
            isMaster = true,
            canSend = true,
            deletingHintId = null,
            hintImages = emptyMap(),
            failedHintImageIds = emptySet(),
            onSendHintClicked = {},
            onDeleteHintClicked = {},
            onHintImageClicked = {},
            onHintImageRetried = {},
        )
    }
}
