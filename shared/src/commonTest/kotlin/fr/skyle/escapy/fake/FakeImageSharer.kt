package fr.skyle.escapy.fake

import androidx.compose.ui.graphics.ImageBitmap
import fr.skyle.escapy.platform.share.ImageSharer

class FakeImageSharer : ImageSharer {

    /** The names of the files shared. */
    val calls = mutableListOf<String>()

    override suspend fun sharePng(image: ImageBitmap, fileName: String) {
        calls += fileName
    }
}
