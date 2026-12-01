package fr.skyle.escapy.ui.core.mission

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.skyle.escapy.designsystem.theme.ESTheme
import io.github.alexzhirkevich.qrose.QrCodePainter
import io.github.alexzhirkevich.qrose.options.QrBrush
import io.github.alexzhirkevich.qrose.options.QrColors
import io.github.alexzhirkevich.qrose.options.QrOptions
import io.github.alexzhirkevich.qrose.options.solid

/** What a QR code of a mission does: solve a QR mission, or unlock a mission its scan triggers. */
enum class MissionQrCodeRole {
    SOLVE,
    UNLOCK,
}

/**
 * The QR code of a mission ([content]), for its game master: black on white whatever the theme, with
 * the margin around it a camera needs to find it.
 */
@Composable
fun MissionQrCode(
    content: String,
    contentDescription: String,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val painter = remember(content) { qrCodePainter(content = content) }
    Image(
        modifier = modifier
            .size(size)
            .clip(ESTheme.shapes.medium)
            .background(Color.White)
            .padding(size / 12),
        painter = painter,
        contentDescription = contentDescription,
    )
}

private fun qrCodePainter(content: String): QrCodePainter =
    QrCodePainter(data = content, options = QrOptions(colors = QrColors(dark = QrBrush.solid(Color.Black))))

/**
 * The QR code of a mission as a page to print: the code, black on white, then the title of its
 * mission and what it does ([role]), for the game master to tell the codes apart once printed.
 */
fun missionQrCodeImage(content: String, title: String, role: String, textMeasurer: TextMeasurer): ImageBitmap {
    val density = Density(1f)
    val textWidth = IMAGE_WIDTH - 2 * IMAGE_MARGIN
    val titleLayout = textMeasurer.measure(
        text = title,
        style = TextStyle(color = Color.Black, fontSize = 56.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
        constraints = Constraints.fixedWidth(textWidth),
        density = density,
        maxLines = 3,
    )
    val roleLayout = textMeasurer.measure(
        text = role,
        style = TextStyle(color = Color.DarkGray, fontSize = 40.sp, textAlign = TextAlign.Center),
        constraints = Constraints.fixedWidth(textWidth),
        density = density,
        maxLines = 2,
    )
    val codeSize = textWidth.toFloat()
    val titleTop = IMAGE_MARGIN + codeSize + IMAGE_GAP
    val roleTop = titleTop + titleLayout.size.height + IMAGE_GAP / 2
    val height = (roleTop + roleLayout.size.height + IMAGE_MARGIN).toInt()

    val image = ImageBitmap(width = IMAGE_WIDTH, height = height)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(image), Size(IMAGE_WIDTH.toFloat(), height.toFloat())) {
        drawRect(color = Color.White)
        translate(left = IMAGE_MARGIN.toFloat(), top = IMAGE_MARGIN.toFloat()) {
            with(qrCodePainter(content = content)) { draw(size = Size(codeSize, codeSize)) }
        }
        drawText(textLayoutResult = titleLayout, topLeft = Offset(IMAGE_MARGIN.toFloat(), titleTop))
        drawText(textLayoutResult = roleLayout, topLeft = Offset(IMAGE_MARGIN.toFloat(), roleTop))
    }
    return image
}

/** The name of the file of a printed code: its mission and what it does, without what a file name refuses. */
fun missionQrCodeFileName(title: String, role: String): String {
    fun clean(text: String): String =
        text.map { character -> if (character.isLetterOrDigit() || character in " -_") character else ' ' }
            .joinToString("")
            .replace(Regex(" +"), " ")
            .trim()
    val name = listOf(title, role).map(::clean).filter { part -> part.isNotEmpty() }.joinToString(" - ").take(FILE_NAME_MAX_LENGTH).trim()
    return "${name.ifEmpty { "Escapy" }}.png"
}

// Pixels of the printed page: wide enough for a sharp code on an A4 sheet
private const val IMAGE_WIDTH = 1200
private const val IMAGE_MARGIN = 96
private const val IMAGE_GAP = 48
private const val FILE_NAME_MAX_LENGTH = 80

@Preview
@Composable
private fun PreviewMissionQrCode() {
    ESTheme {
        MissionQrCode(content = "ESCAPY-MISSION:ABCDEFGH23456789", contentDescription = "", size = 200.dp)
    }
}
