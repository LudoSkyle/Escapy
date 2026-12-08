package fr.skyle.escapy.data.archive

import fr.skyle.escapy.data.exception.InvalidArchiveException
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.usePinned
import platform.zlib.Z_NO_FLUSH
import platform.zlib.Z_OK
import platform.zlib.Z_STREAM_END
import platform.zlib.inflate
import platform.zlib.inflateEnd
import platform.zlib.inflateInit2_
import platform.zlib.z_stream
import platform.zlib.zlibVersion

@OptIn(ExperimentalForeignApi::class)
internal actual fun inflateRaw(input: ByteArray, maxSize: Int): ByteArray {
    if (input.isEmpty()) throw InvalidArchiveException("A compressed file is empty")
    return memScoped {
        val stream = alloc<z_stream>()
        // Negative bits: a raw stream, without zlib header, as zip archives store them
        if (inflateInit2_(stream.ptr, -MAX_WINDOW_BITS, zlibVersion(), sizeOf<z_stream>().toInt()) != Z_OK) {
            throw InvalidArchiveException("The archive cannot be uncompressed")
        }
        try {
            val chunks = mutableListOf<ByteArray>()
            var total = 0
            val buffer = ByteArray(BUFFER_SIZE)
            input.usePinned { pinnedInput ->
                buffer.usePinned { pinnedBuffer ->
                    stream.next_in = pinnedInput.addressOf(0).reinterpret()
                    stream.avail_in = input.size.convert()
                    while (true) {
                        stream.next_out = pinnedBuffer.addressOf(0).reinterpret()
                        stream.avail_out = buffer.size.convert()
                        val result = inflate(stream.ptr, Z_NO_FLUSH)
                        if (result != Z_OK && result != Z_STREAM_END) throw InvalidArchiveException("A compressed file is damaged")
                        val produced = buffer.size - stream.avail_out.toInt()
                        chunks += buffer.copyOf(produced)
                        total += produced
                        if (total > maxSize) throw InvalidArchiveException("A file is too large once uncompressed")
                        if (result == Z_STREAM_END) break
                        if (produced == 0 && stream.avail_in.toInt() == 0) throw InvalidArchiveException("A compressed file ends too early")
                    }
                }
            }
            val output = ByteArray(total)
            var offset = 0
            for (chunk in chunks) {
                chunk.copyInto(output, destinationOffset = offset)
                offset += chunk.size
            }
            output
        } finally {
            inflateEnd(stream.ptr)
        }
    }
}

private const val MAX_WINDOW_BITS = 15
private const val BUFFER_SIZE = 64 * 1024
