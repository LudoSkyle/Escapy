package fr.skyle.escapy.data.archive

import fr.skyle.escapy.data.exception.InvalidArchiveException
import java.io.ByteArrayOutputStream
import java.util.zip.DataFormatException
import java.util.zip.Inflater

internal actual fun inflateRaw(input: ByteArray, maxSize: Int): ByteArray {
    // Without header, the Inflater wants one byte more than the stream (see its documentation)
    val inflater = Inflater(true).apply { setInput(input + 0) }
    try {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_SIZE)
        while (!inflater.finished()) {
            val count = inflater.inflate(buffer)
            if (count == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                throw InvalidArchiveException("A compressed file ends too early")
            }
            output.write(buffer, 0, count)
            if (output.size() > maxSize) throw InvalidArchiveException("A file is too large once uncompressed")
        }
        return output.toByteArray()
    } catch (exception: DataFormatException) {
        throw InvalidArchiveException("A compressed file is damaged", exception)
    } finally {
        inflater.end()
    }
}

private const val BUFFER_SIZE = 64 * 1024
