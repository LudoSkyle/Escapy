package fr.skyle.escapy.ui.core.hint

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import co.touchlab.kermit.Logger
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicator
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicatorDefaults
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.platform.window.fullScreenDialogProperties
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_retry_image
import fr.skyle.escapy.resources.hint_image
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource

/** [jpeg] decoded away from the main thread; null while decoding, or when it cannot be. */
@Composable
fun rememberDecodedImage(jpeg: ByteArray?): ImageBitmap? {
    val image by produceState<ImageBitmap?>(initialValue = null, jpeg) {
        value = jpeg?.let { bytes ->
            withContext(Dispatchers.Default) {
                try {
                    bytes.decodeToImageBitmap()
                } catch (exception: IllegalArgumentException) {
                    Logger.w(throwable = exception) { "Failed to decode the image of a hint" }
                    null
                }
            }
        }
    }
    return image
}

/**
 * The image of a hint, as wide as its card: a placeholder while it loads, a way to load it again if
 * it failed. A touch shows it full screen.
 */
@Composable
fun HintImage(
    jpeg: ByteArray?,
    isFailed: Boolean,
    onClick: () -> Unit,
    onRetryClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val image = rememberDecodedImage(jpeg = jpeg)
    val shape = ESTheme.shapes.medium
    when {
        // As wide as the card, as high as its proportions ask, up to a limit: a tall photo fits in it
        image != null -> BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
            val height = minOf(maxWidth * (image.height.toFloat() / image.width.coerceAtLeast(1)), IMAGE_MAX_HEIGHT)
            Image(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height)
                    .clip(shape)
                    .clickable(role = Role.Image, onClick = onClick),
                bitmap = image,
                contentDescription = stringResource(Res.string.hint_image),
                contentScale = ContentScale.Fit,
            )
        }

        isFailed -> Box(
            modifier = modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(shape)
                .background(ESTheme.colors.surfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            ESButton(
                text = stringResource(Res.string.action_retry_image),
                onClick = onRetryClicked,
                style = ESButtonDefaults.Style.TEXT,
                size = ESButtonDefaults.Size.MEDIUM,
            )
        }

        else -> Box(
            modifier = modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(shape)
                .background(ESTheme.colors.surfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            ESProgressIndicator(
                style = ESProgressIndicatorDefaults.Style.PRIMARY,
                size = ESProgressIndicatorDefaults.Size.SMALL,
            )
        }
    }
}

/** The image of a hint over the whole screen, closed by a touch or the back gesture. */
@Composable
fun HintImageViewer(jpeg: ByteArray, onDismiss: () -> Unit) {
    val image = rememberDecodedImage(jpeg = jpeg)
    Dialog(
        onDismissRequest = onDismiss,
        properties = fullScreenDialogProperties(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ESTheme.colors.background)
                .clickable(onClick = onDismiss)
                .safeDrawingPadding()
                .padding(ESTheme.spacing.s),
            contentAlignment = Alignment.Center,
        ) {
            if (image != null) {
                Image(
                    modifier = Modifier.fillMaxSize(),
                    bitmap = image,
                    contentDescription = stringResource(Res.string.hint_image),
                    contentScale = ContentScale.Fit,
                )
            }
        }
    }
}

private val IMAGE_MAX_HEIGHT = 320.dp
