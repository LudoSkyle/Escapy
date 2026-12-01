package fr.skyle.escapy.platform.share

import androidx.compose.ui.graphics.ImageBitmap

/** The share sheet of the system: to print, save or send, with what the phone offers. */
interface ShareSheet {

    /** Shares an image, as a PNG file named [fileName]. */
    suspend fun sharePng(image: ImageBitmap, fileName: String)

    /** Shares [text], a message with a link, to send by the apps of the phone. */
    suspend fun shareText(text: String)
}
