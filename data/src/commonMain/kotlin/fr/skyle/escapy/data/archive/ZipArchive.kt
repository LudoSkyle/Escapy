package fr.skyle.escapy.data.archive

import fr.skyle.escapy.data.exception.InvalidArchiveException

/** A file of a zip archive: its path inside, with / between folders, and its bytes. */
class ZipEntry(
    val name: String,
    val bytes: ByteArray,
)

/**
 * Zip archives, in common code: written without compression (the images already are), read stored or
 * compressed (DEFLATE), as the zip of a computer makes them. Read from the central directory, which
 * holds the sizes a streamed archive leaves out of its local headers. The folders, the files the Mac
 * adds (__MACOSX/, .DS_Store, ._*) and one folder around everything are left out. ZIP64, ciphered
 * files and other compressions are refused, and so is an archive past its limits, the sizes it
 * declares never trusted.
 */
object ZipArchive {

    const val MAX_ARCHIVE_BYTES = 64 * 1024 * 1024
    const val MAX_ENTRIES = 200
    const val MAX_ENTRY_BYTES = 8 * 1024 * 1024
    const val MAX_TOTAL_BYTES = 64 * 1024 * 1024

    fun write(entries: List<ZipEntry>): ByteArray {
        val output = ByteSink()
        val central = ByteSink()
        for (entry in entries) {
            val name = entry.name.encodeToByteArray()
            val crc = Crc32.of(entry.bytes)
            val offset = output.size
            output.int(LOCAL_HEADER)
            output.short(VERSION_NEEDED)
            output.short(FLAG_UTF8)
            output.short(METHOD_STORED)
            output.short(DOS_TIME)
            output.short(DOS_DATE)
            output.int(crc)
            output.int(entry.bytes.size)
            output.int(entry.bytes.size)
            output.short(name.size)
            output.short(0)
            output.bytes(name)
            output.bytes(entry.bytes)

            central.int(CENTRAL_HEADER)
            central.short(VERSION_NEEDED)
            central.short(VERSION_NEEDED)
            central.short(FLAG_UTF8)
            central.short(METHOD_STORED)
            central.short(DOS_TIME)
            central.short(DOS_DATE)
            central.int(crc)
            central.int(entry.bytes.size)
            central.int(entry.bytes.size)
            central.short(name.size)
            central.short(0)
            central.short(0)
            central.short(0)
            central.short(0)
            central.int(0)
            central.int(offset)
            central.bytes(name)
        }
        val centralOffset = output.size
        output.bytes(central.toByteArray())
        output.int(END_OF_CENTRAL_DIRECTORY)
        output.short(0)
        output.short(0)
        output.short(entries.size)
        output.short(entries.size)
        output.int(central.size)
        output.int(centralOffset)
        output.short(0)
        return output.toByteArray()
    }

    /** The files of [archive], by their path inside, the folder around everything taken off. */
    fun read(archive: ByteArray): Map<String, ByteArray> {
        if (archive.size > MAX_ARCHIVE_BYTES) throw InvalidArchiveException("The archive is too large")
        val end = findEndOfCentralDirectory(archive)
        val count = archive.u16(end + 10)
        val centralSize = archive.u32(end + 12)
        val centralOffset = archive.u32(end + 16)
        if (count == 0xFFFF || centralSize == 0xFFFFFFFFL || centralOffset == 0xFFFFFFFFL) {
            throw InvalidArchiveException("ZIP64 archives are not read")
        }
        if (archive.u16(end + 4) != 0 || archive.u16(end + 6) != 0) throw InvalidArchiveException("Split archives are not read")
        if (count > MAX_ENTRIES) throw InvalidArchiveException("The archive has too many files")

        val files = LinkedHashMap<String, ByteArray>()
        var total = 0L
        var position = centralOffset.toIntChecked(archive)
        repeat(count) {
            if (archive.u32(position) != CENTRAL_HEADER.toLong() and 0xFFFFFFFFL) throw InvalidArchiveException("The central directory is damaged")
            val flags = archive.u16(position + 8)
            val method = archive.u16(position + 10)
            val crc = archive.u32(position + 16).toInt()
            val compressedSize = archive.u32(position + 20)
            val size = archive.u32(position + 24)
            val nameLength = archive.u16(position + 28)
            val extraLength = archive.u16(position + 30)
            val commentLength = archive.u16(position + 32)
            val localOffset = archive.u32(position + 42)
            val name = archive.slice(position + 46, nameLength).decodeToString()
            position += 46 + nameLength + extraLength + commentLength

            if (isLeftOut(name)) return@repeat
            if (flags and FLAG_ENCRYPTED != 0) throw InvalidArchiveException("Ciphered files are not read")
            if (compressedSize == 0xFFFFFFFFL || size == 0xFFFFFFFFL || localOffset == 0xFFFFFFFFL) {
                throw InvalidArchiveException("ZIP64 archives are not read")
            }
            if (size > MAX_ENTRY_BYTES) throw InvalidArchiveException("A file of the archive is too large")

            val local = localOffset.toIntChecked(archive)
            if (archive.u32(local) != LOCAL_HEADER.toLong() and 0xFFFFFFFFL) throw InvalidArchiveException("A file of the archive is damaged")
            val dataStart = local + 30 + archive.u16(local + 26) + archive.u16(local + 28)
            val data = archive.slice(dataStart, compressedSize.toIntChecked(archive))
            val bytes = when (method) {
                METHOD_STORED -> data
                METHOD_DEFLATED -> inflateRaw(data, maxSize = MAX_ENTRY_BYTES)
                else -> throw InvalidArchiveException("A file of the archive is compressed in a way the app does not read")
            }
            if (bytes.size.toLong() != size || Crc32.of(bytes) != crc) throw InvalidArchiveException("A file of the archive is damaged")
            total += bytes.size
            if (total > MAX_TOTAL_BYTES) throw InvalidArchiveException("The archive is too large once uncompressed")
            if (files.put(name, bytes) != null) throw InvalidArchiveException("Two files of the archive have the same path")
        }
        return withoutWrappingFolder(files)
    }

    // A folder, or what a Mac adds to an archive it makes
    private fun isLeftOut(name: String): Boolean {
        val fileName = name.substringAfterLast('/')
        return name.endsWith("/") || name.startsWith("__MACOSX/") || fileName == ".DS_Store" || fileName.startsWith("._")
    }

    // An archive made by compressing a folder holds it around every file
    private fun withoutWrappingFolder(files: Map<String, ByteArray>): Map<String, ByteArray> {
        val folder = files.keys.firstOrNull()?.substringBefore('/', missingDelimiterValue = "") ?: return files
        if (folder.isEmpty() || files.keys.any { name -> !name.startsWith("$folder/") }) return files
        return files.mapKeys { (name, _) -> name.removePrefix("$folder/") }
    }

    private fun findEndOfCentralDirectory(archive: ByteArray): Int {
        val last = archive.size - END_RECORD_SIZE
        val first = (last - MAX_COMMENT_LENGTH).coerceAtLeast(0)
        for (position in last downTo first) {
            if (archive.u32(position) == END_OF_CENTRAL_DIRECTORY.toLong() and 0xFFFFFFFFL) return position
        }
        throw InvalidArchiveException("This is no zip archive")
    }

    private fun Long.toIntChecked(archive: ByteArray): Int {
        if (this < 0 || this > archive.size) throw InvalidArchiveException("The archive is damaged")
        return toInt()
    }

    private fun ByteArray.slice(start: Int, length: Int): ByteArray {
        if (start < 0 || length < 0 || start.toLong() + length > size) throw InvalidArchiveException("The archive is damaged")
        return copyOfRange(start, start + length)
    }

    private fun ByteArray.u16(position: Int): Int {
        if (position < 0 || position + 2 > size) throw InvalidArchiveException("The archive is damaged")
        return (this[position].toInt() and 0xFF) or ((this[position + 1].toInt() and 0xFF) shl 8)
    }

    private fun ByteArray.u32(position: Int): Long {
        if (position < 0 || position + 4 > size) throw InvalidArchiveException("The archive is damaged")
        return u16(position).toLong() or (u16(position + 2).toLong() shl 16)
    }

    private const val LOCAL_HEADER = 0x04034b50
    private const val CENTRAL_HEADER = 0x02014b50
    private const val END_OF_CENTRAL_DIRECTORY = 0x06054b50
    private const val END_RECORD_SIZE = 22
    private const val MAX_COMMENT_LENGTH = 0xFFFF
    private const val VERSION_NEEDED = 20
    private const val FLAG_ENCRYPTED = 0x0001
    private const val FLAG_UTF8 = 0x0800
    private const val METHOD_STORED = 0
    private const val METHOD_DEFLATED = 8
    // 1 January 1980, the first day of the zip format: the archive is the same whenever it is made
    private const val DOS_TIME = 0
    private const val DOS_DATE = (0 shl 9) or (1 shl 5) or 1
}

/** Bytes written little-endian, as zip archives are. */
private class ByteSink {
    private var buffer = ByteArray(1024)
    var size = 0
        private set

    fun short(value: Int) {
        ensure(2)
        buffer[size++] = value.toByte()
        buffer[size++] = (value shr 8).toByte()
    }

    fun int(value: Int) {
        short(value and 0xFFFF)
        short(value ushr 16)
    }

    fun bytes(value: ByteArray) {
        ensure(value.size)
        value.copyInto(buffer, destinationOffset = size)
        size += value.size
    }

    fun toByteArray(): ByteArray = buffer.copyOf(size)

    private fun ensure(more: Int) {
        if (size + more <= buffer.size) return
        var capacity = buffer.size
        while (capacity < size + more) capacity *= 2
        buffer = buffer.copyOf(capacity)
    }
}
