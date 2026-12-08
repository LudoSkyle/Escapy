package fr.skyle.escapy.platform.image

import fr.skyle.escapy.domain.image.HintImageNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Decodes and encodes again off the main thread, as the image picker does. */
internal class AndroidHintImageNormalizer : HintImageNormalizer {
    override suspend fun normalize(jpeg: ByteArray): ByteArray? = withContext(Dispatchers.Default) { hintJpegOf(bytes = jpeg) }
}
