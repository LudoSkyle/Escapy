package fr.skyle.escapy.platform.image

import fr.skyle.escapy.domain.image.HintImageNormalizer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIImage

/** Decodes with UIImage and draws again, as the image picker does, off the main thread. */
internal class IosHintImageNormalizer : HintImageNormalizer {

    @OptIn(ExperimentalForeignApi::class)
    override suspend fun normalize(jpeg: ByteArray): ByteArray? = withContext(Dispatchers.Default) {
        if (jpeg.isEmpty()) return@withContext null
        val data = jpeg.usePinned { pinned -> NSData.create(bytes = pinned.addressOf(0), length = jpeg.size.toULong()) }
        UIImage.imageWithData(data)?.hintJpeg()
    }
}
