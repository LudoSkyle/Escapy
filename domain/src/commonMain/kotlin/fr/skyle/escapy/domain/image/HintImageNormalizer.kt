package fr.skyle.escapy.domain.image

/**
 * Makes an image of a hint as one picked in the app: turned upright, scaled down, encoded again as a
 * JPEG, which keeps no metadata (neither the place nor the date of a photo). Done by the platform.
 */
interface HintImageNormalizer {

    /** The image [jpeg] normalized, or null when it cannot be read. */
    suspend fun normalize(jpeg: ByteArray): ByteArray?
}
