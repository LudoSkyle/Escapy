package fr.skyle.escapy.platform.share

import androidx.compose.ui.graphics.ImageBitmap

/**
 * Hands an image to the share sheet of the system, as a PNG file named [fileName]: to print it, save
 * it or send it, with what the phone offers.
 */
interface ImageSharer {
    suspend fun sharePng(image: ImageBitmap, fileName: String)
}
