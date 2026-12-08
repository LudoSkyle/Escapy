package fr.skyle.escapy.data.archive

import fr.skyle.escapy.data.exception.ArchiveTooNewException
import fr.skyle.escapy.data.exception.InvalidArchiveException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * A scenario read from an archive, checked for its form only: what it holds is the server's to check
 * when it is imported. Its [images], JPEGs by hint, may be replaced before ([withImages]).
 */
class ScenarioArchive internal constructor(
    internal val file: ScenarioArchiveFile,
    val images: Map<String, ByteArray>,
) {
    val title: String
        get() = file.title

    fun withImages(images: Map<String, ByteArray>): ScenarioArchive = ScenarioArchive(file = file, images = images)

    companion object {
        const val FORMAT = "escapy-scenario"
        const val VERSION = 1
        const val SCENARIO_FILE = "scenario.json"
        const val MIME_TYPE = "application/zip"

        private val json = Json {
            prettyPrint = true
            encodeDefaults = true
            // A null left out reads as null: a person editing the file writes what matters only
            explicitNulls = false
            ignoreUnknownKeys = true
        }

        /** The path of the image of the hint [hintId] in an archive the app writes. */
        internal fun imagePathOf(hintId: String): String = "hints/$hintId.jpg"

        internal fun encode(file: ScenarioArchiveFile, images: Map<String, ByteArray>): ByteArray {
            val entries = listOf(ZipEntry(SCENARIO_FILE, json.encodeToString(ScenarioArchiveFile.serializer(), file).encodeToByteArray())) +
                file.hints.mapNotNull { hint -> hint.image?.let { path -> images[hint.id]?.let { bytes -> ZipEntry(path, bytes) } } }
            return ZipArchive.write(entries)
        }

        /** The scenario an archive holds, its images read by the paths its hints name. */
        fun decode(archive: ByteArray): ScenarioArchive {
            val files = ZipArchive.read(archive)
            val text = files[SCENARIO_FILE]?.decodeToString() ?: throw InvalidArchiveException("The archive holds no $SCENARIO_FILE")
            val file = try {
                json.decodeFromString(ScenarioArchiveFile.serializer(), text)
            } catch (exception: SerializationException) {
                throw InvalidArchiveException("The $SCENARIO_FILE cannot be read", exception)
            } catch (exception: IllegalArgumentException) {
                throw InvalidArchiveException("The $SCENARIO_FILE cannot be read", exception)
            }
            if (file.format != FORMAT) throw InvalidArchiveException("The archive holds no scenario of the app")
            if (file.version > VERSION) throw ArchiveTooNewException(version = file.version)
            if (file.version < 1) throw InvalidArchiveException("The version of the archive is unknown")
            val images = file.hints.mapNotNull { hint ->
                val path = hint.image ?: return@mapNotNull null
                // Looked up by the exact name the file gives: no path is ever made from a name
                val bytes = files[path] ?: throw InvalidArchiveException("The archive holds no $path")
                if (bytes.size < 2 || bytes[0] != 0xFF.toByte() || bytes[1] != 0xD8.toByte()) {
                    throw InvalidArchiveException("$path is no JPEG image")
                }
                hint.id to bytes
            }.toMap()
            return ScenarioArchive(file = file, images = images)
        }
    }
}
