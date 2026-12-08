package fr.skyle.escapy.data.archive

/** The CRC-32 of zip archives (IEEE 802.3, reflected), which each file of an archive carries. */
internal object Crc32 {

    private val TABLE = IntArray(256) { index ->
        var value = index
        repeat(8) { value = if (value and 1 != 0) (value ushr 1) xor POLYNOMIAL else value ushr 1 }
        value
    }

    fun of(bytes: ByteArray): Int {
        var crc = -1
        for (byte in bytes) {
            crc = TABLE[(crc xor byte.toInt()) and 0xFF] xor (crc ushr 8)
        }
        return crc.inv()
    }

    private const val POLYNOMIAL = 0xEDB88320.toInt()
}
