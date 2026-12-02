package fr.skyle.escapy.fake

import androidx.compose.ui.graphics.ImageBitmap
import fr.skyle.escapy.platform.share.ShareSheet

class FakeShareSheet : ShareSheet {

    /** The names of the files shared. */
    val calls = mutableListOf<String>()

    /** The texts shared. */
    val texts = mutableListOf<String>()

    override suspend fun sharePng(image: ImageBitmap, fileName: String) {
        calls += fileName
    }

    /** The files shared, by name. */
    val files = mutableMapOf<String, ByteArray>()

    override suspend fun shareFile(bytes: ByteArray, fileName: String, mimeType: String) {
        files[fileName] = bytes
    }

    override suspend fun shareText(text: String) {
        texts += text
    }
}
