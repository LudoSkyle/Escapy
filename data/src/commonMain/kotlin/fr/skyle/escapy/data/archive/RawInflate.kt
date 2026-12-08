package fr.skyle.escapy.data.archive

/**
 * The bytes a raw DEFLATE stream (without zlib header, as zip archives store them) holds, by the zlib
 * of the platform. Fails with InvalidArchiveException on damaged data, or once more than [maxSize]
 * bytes come out: the size an archive declares is never trusted.
 */
internal expect fun inflateRaw(input: ByteArray, maxSize: Int): ByteArray
