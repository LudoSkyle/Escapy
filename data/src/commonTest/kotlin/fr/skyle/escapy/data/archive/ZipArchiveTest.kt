package fr.skyle.escapy.data.archive

import fr.skyle.escapy.data.exception.InvalidArchiveException
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@OptIn(ExperimentalEncodingApi::class)
class ZipArchiveTest {

    @Test
    fun `an archive written is read back as it was`() {
        // Given
        val json = "{ \"title\": \"Le manoir\" }".encodeToByteArray()
        val image = ByteArray(5000) { index -> (index % 251).toByte() }

        // When
        val files = ZipArchive.read(ZipArchive.write(listOf(ZipEntry("scenario.json", json), ZipEntry("hints/map.jpg", image))))

        // Then
        assertEquals(expected = listOf("scenario.json", "hints/map.jpg"), actual = files.keys.toList())
        assertContentEquals(expected = json, actual = files.getValue("scenario.json"))
        assertContentEquals(expected = image, actual = files.getValue("hints/map.jpg"))
    }

    @Test
    fun `an archive made by a computer is read compressed without its folder nor what a Mac adds`() {
        // When
        val files = ZipArchive.read(Base64.decode(FINDER_ZIP))

        // Then
        assertEquals(expected = setOf("scenario.json", "hints/map.jpg"), actual = files.keys)
        assertEquals(expected = true, actual = files.getValue("scenario.json").decodeToString().contains("\"format\": \"escapy-scenario\""))
        assertEquals(expected = 30, actual = files.getValue("hints/map.jpg").size)
    }

    @Test
    fun `a streamed archive is read from its central directory`() {
        // When
        val files = ZipArchive.read(Base64.decode(STREAMED_ZIP))

        // Then
        assertEquals(expected = 112, actual = files.getValue("-").size)
    }

    @Test
    fun `no archive or a damaged or ciphered file is refused`() {
        // Given
        val written = ZipArchive.write(listOf(ZipEntry("scenario.json", "{}".encodeToByteArray())))
        val damaged = written.copyOf().also { bytes -> bytes[30 + "scenario.json".length] = 'x'.code.toByte() }
        val centralFlags = written.size - 22 - (46 + "scenario.json".length) + 8
        val ciphered = written.copyOf().also { bytes -> bytes[centralFlags] = (bytes[centralFlags].toInt() or 1).toByte() }

        // When Then
        assertFailsWith<InvalidArchiveException> { ZipArchive.read("not a zip at all, not even close".encodeToByteArray()) }
        assertFailsWith<InvalidArchiveException> { ZipArchive.read(damaged) }
        assertFailsWith<InvalidArchiveException> { ZipArchive.read(ciphered) }
    }

    private companion object {
        // zip -r -9 of a folder holding scenario.json, hints/map.jpg and .DS_Store, then __MACOSX/._x
        const val FINDER_ZIP = "UEsDBAoAAAAAAIZ0gl0AAAAAAAAAAAAAAAAFABwAd3JhcC9VVAkAA8seEGvLHhBrdXgLAAEE9wEAAAQAAAAAUEsDBAoAAAAAAIZ0gl0AAAAAAAAAAAAAAAAOABwAd3JhcC8uRFNfU3RvcmVVVAkAA8seEGvLHhBrdXgLAAEE9wEAAAQAAAAAUEsDBBQAAgAIAIZ0gl06X4cRUAAAAHAAAAASABwAd3JhcC9zY2VuYXJpby5qc29uVVQJAAPLHhBryx4Qa3V4CwABBPcBAAAEAAAAAKvmUlBQSssvyk0sUbJSUEotTk4sqNQtTk7NSyzKzFfSAUmXpRYVZ+bnAeUNwfySzJKcVJBqn1SF3MS8/MwihZRShZLU4hIdhRw8QkpctVwAUEsDBAoAAAAAAIZ0gl0AAAAAAAAAAAAAAAALABwAd3JhcC9oaW50cy9VVAkAA8seEGvLHhBrdXgLAAEE9wEAAAQAAAAAUEsDBBQAAgAIAIZ0gl2f/+bFEgAAAB4AAAASABwAd3JhcC9oaW50cy9tYXAuanBnVVQJAAPLHhBryx4Qa3V4CwABBPcBAAAEAAAAAPt/4/+DtMTs1KyC1HR0+v9NAFBLAwQKAAAAAACGdIJdB3XUbQUAAAAFAAAADAAcAF9fTUFDT1NYLy5feFVUCQADyx4Qa8seEGt1eAsAAQT3AQAABAAAAABqdW5rClBLAQIeAwoAAAAAAIZ0gl0AAAAAAAAAAAAAAAAFABgAAAAAAAAAEADtQQAAAAB3cmFwL1VUBQADyx4Qa3V4CwABBPcBAAAEAAAAAFBLAQIeAwoAAAAAAIZ0gl0AAAAAAAAAAAAAAAAOABgAAAAAAAAAAACkgT8AAAB3cmFwLy5EU19TdG9yZVVUBQADyx4Qa3V4CwABBPcBAAAEAAAAAFBLAQIeAxQAAgAIAIZ0gl06X4cRUAAAAHAAAAASABgAAAAAAAEAAACkgYcAAAB3cmFwL3NjZW5hcmlvLmpzb25VVAUAA8seEGt1eAsAAQT3AQAABAAAAABQSwECHgMKAAAAAACGdIJdAAAAAAAAAAAAAAAACwAYAAAAAAAAABAA7UEjAQAAd3JhcC9oaW50cy9VVAUAA8seEGt1eAsAAQT3AQAABAAAAABQSwECHgMUAAIACACGdIJdn//mxRIAAAAeAAAAEgAYAAAAAAABAAAApIFoAQAAd3JhcC9oaW50cy9tYXAuanBnVVQFAAPLHhBrdXgLAAEE9wEAAAQAAAAAUEsBAh4DCgAAAAAAhnSCXQd11G0FAAAABQAAAAwAGAAAAAAAAQAAAKSBxgEAAF9fTUFDT1NYLy5feFVUBQADyx4Qa3V4CwABBPcBAAAEAAAAAFBLBQYAAAAABgAGAPIBAAARAgAAAAA="

        // The scenario.json piped into zip: sizes in a data descriptor, after the data
        const val STREAMED_ZIP = "UEsDBC0ACAAIALx0gl0AAAAA//////////8BABQALQEAEAAAAAAAAAAAAAAAAAAAAAAAq+ZSUFBKyy/KTSxRslJQSi1OTiyo1C1OTs1LLMrMV9IBSZelFhVn5ucB5Q3B/JLMkpxUkGqfVIXcxLz8zCKFlFKFktTiEh2FHDxCSly1XABQSwcIOl+HEVAAAAAAAAAAcAAAAAAAAABQSwECHgMtAAgACAC8dIJdOl+HEVAAAABwAAAAAQAAAAAAAAABAAAAsBEAAAAALVBLBQYAAAAAAQABAC8AAACbAAAAAAA="
    }
}
