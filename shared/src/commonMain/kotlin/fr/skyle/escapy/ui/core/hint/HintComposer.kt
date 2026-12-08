package fr.skyle.escapy.ui.core.hint

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.iconbutton.ESIconButton
import fr.skyle.escapy.designsystem.core.iconbutton.ESIconButtonDefaults
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.core.textfield.ESTextField
import fr.skyle.escapy.designsystem.core.textfield.ESTextFieldDefaults
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_pick_image
import fr.skyle.escapy.resources.action_remove_image
import fr.skyle.escapy.resources.action_take_photo
import fr.skyle.escapy.resources.hint_caption_field
import fr.skyle.escapy.resources.hint_field
import fr.skyle.escapy.resources.hint_image
import fr.skyle.escapy.resources.hint_image_progress
import fr.skyle.escapy.resources.ic_close
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * What the game master writes in the dialog of a hint: a text, or an image from the photos or the
 * camera with a caption that may be empty; the part of the image sent while it is sent.
 */
@Composable
fun HintComposer(
    draft: String,
    image: ByteArray?,
    // From 0 to 1 while the image is sent, null otherwise
    uploadProgress: Float?,
    isSending: Boolean,
    canTakePhoto: Boolean,
    // Why the last image did not come, if it did not
    error: String?,
    // What is wrong with the text, told under it once the hint is sent
    textError: String?,
    onDraftChanged: (String) -> Unit,
    onPickImageClicked: () -> Unit,
    onTakePhotoClicked: () -> Unit,
    onImageRemoved: () -> Unit,
) {
    // The text is what is written here: the keyboard opens with the sheet
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequester) {
        focusRequester.requestFocus()
    }

    Column(verticalArrangement = Arrangement.spacedBy(ESTheme.spacing.s)) {
        if (image != null) {
            val decoded = rememberDecodedImage(jpeg = image)
            Box(modifier = Modifier.fillMaxWidth()) {
                if (decoded != null) {
                    Image(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(ESTheme.shapes.medium),
                        bitmap = decoded,
                        contentDescription = stringResource(Res.string.hint_image),
                        contentScale = ContentScale.Crop,
                    )
                }
                if (!isSending) {
                    ESIconButton(
                        modifier = Modifier.align(Alignment.TopEnd),
                        icon = painterResource(Res.drawable.ic_close),
                        contentDescription = stringResource(Res.string.action_remove_image),
                        onClick = onImageRemoved,
                        style = ESIconButtonDefaults.Style.STANDARD,
                        size = ESIconButtonDefaults.Size.MEDIUM,
                    )
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(ESTheme.spacing.s)) {
                ESButton(
                    text = stringResource(Res.string.action_pick_image),
                    onClick = onPickImageClicked,
                    style = ESButtonDefaults.Style.SECONDARY,
                    size = ESButtonDefaults.Size.MEDIUM,
                    isEnabled = !isSending,
                )
                if (canTakePhoto) {
                    ESButton(
                        text = stringResource(Res.string.action_take_photo),
                        onClick = onTakePhotoClicked,
                        style = ESButtonDefaults.Style.SECONDARY,
                        size = ESButtonDefaults.Size.MEDIUM,
                        isEnabled = !isSending,
                    )
                }
            }
        }

        if (error != null) {
            ESText(
                text = error,
                style = ESTheme.typography.bodySmall,
                color = ESTheme.colors.error,
            )
        }

        ESTextField(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            value = draft,
            onValueChange = onDraftChanged,
            label = stringResource(if (image != null) Res.string.hint_caption_field else Res.string.hint_field),
            kind = ESTextFieldDefaults.Kind.MESSAGE,
            style = ESTextFieldDefaults.Style.STANDARD,
            isEnabled = !isSending,
            errorMessage = textError,
        )

        if (uploadProgress != null) {
            ESText(
                modifier = Modifier.padding(top = ESTheme.spacing.xxs),
                text = stringResource(Res.string.hint_image_progress, (uploadProgress * PERCENT).roundToInt().toString()),
                style = ESTheme.typography.bodySmall,
                color = ESTheme.colors.textSecondary,
            )
        }
    }
}

private const val PERCENT = 100
