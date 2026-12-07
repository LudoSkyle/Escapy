package fr.skyle.escapy.ui.core.hint

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import co.touchlab.kermit.Logger
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.iconbutton.ESIconButton
import fr.skyle.escapy.designsystem.core.iconbutton.ESIconButtonDefaults
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicator
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicatorDefaults
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.platform.window.fullScreenDialogProperties
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_close
import fr.skyle.escapy.resources.action_retry_image
import fr.skyle.escapy.resources.hint_image
import fr.skyle.escapy.resources.ic_close
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.painterResource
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

/**
 * The image of a hint over the whole screen, to look at closely: pinched to zoom in up to five times,
 * moved with a finger once zoomed, and a double touch zooms in where it lands or back out. Its button
 * or the back gesture closes it.
 */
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
                .background(ESTheme.colors.background),
        ) {
            if (image != null) {
                ZoomableImage(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .padding(ESTheme.spacing.s),
                    image = image,
                )
            }

            ESIconButton(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .safeDrawingPadding()
                    .padding(ESTheme.spacing.xs),
                icon = painterResource(Res.drawable.ic_close),
                contentDescription = stringResource(Res.string.action_close),
                onClick = onDismiss,
                style = ESIconButtonDefaults.Style.FILLED,
                size = ESIconButtonDefaults.Size.MEDIUM,
            )
        }
    }
}

@Composable
private fun ZoomableImage(image: ImageBitmap, modifier: Modifier = Modifier) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }

    // Never past the edges of the image zoomed in, fitted in its box: no empty side comes into view
    fun bounded(candidate: Offset, atScale: Float): Offset {
        val fit = minOf(size.width / image.width.toFloat(), size.height / image.height.toFloat())
        val maxX = ((image.width * fit * atScale - size.width) / 2f).coerceAtLeast(0f)
        val maxY = ((image.height * fit * atScale - size.height) / 2f).coerceAtLeast(0f)
        return Offset(x = candidate.x.coerceIn(-maxX, maxX), y = candidate.y.coerceIn(-maxY, maxY))
    }

    // The point under [focus] stays under it while the scale changes
    fun zoomed(focus: Offset, toScale: Float): Offset {
        val center = Offset(x = size.width / 2f, y = size.height / 2f)
        return focus - center - (focus - center - offset) * (toScale / scale)
    }

    Image(
        modifier = modifier
            .onSizeChanged { measured -> size = measured }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { tap ->
                        val toScale = if (scale > 1f) 1f else DOUBLE_TAP_SCALE
                        offset = bounded(candidate = zoomed(focus = tap, toScale = toScale), atScale = toScale)
                        scale = toScale
                    },
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val toScale = (scale * zoom).coerceIn(1f, MAX_SCALE)
                    offset = bounded(candidate = zoomed(focus = centroid, toScale = toScale) + pan, atScale = toScale)
                    scale = toScale
                }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            },
        bitmap = image,
        contentDescription = stringResource(Res.string.hint_image),
        contentScale = ContentScale.Fit,
    )
}

private const val MAX_SCALE = 5f
private const val DOUBLE_TAP_SCALE = 2.5f

private val IMAGE_MAX_HEIGHT = 320.dp
