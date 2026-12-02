package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.data.archive.ZipArchive
import fr.skyle.escapy.data.archive.ZipEntry
import fr.skyle.escapy.data.exception.FunctionFailureException
import fr.skyle.escapy.data.model.StoredScenarioArchive
import fr.skyle.escapy.domain.exception.InvalidScenarioArchiveException
import fr.skyle.escapy.domain.exception.ScenarioArchiveTooNewException
import fr.skyle.escapy.domain.exception.ScenarioNotFoundException
import fr.skyle.escapy.domain.exception.TooManyScenariosException
import fr.skyle.escapy.domain.fake.FakeScenarioRepository
import fr.skyle.escapy.domain.image.HintImageNormalizer
import fr.skyle.escapy.domain.model.ImportedScenario
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ScenarioArchiveUseCasesTest {

    private val scenarioRepository = FakeScenarioRepository()

    // Normalizes by adding a byte, or cannot read an image starting with 0
    private val normalizer = object : HintImageNormalizer {
        val read = mutableListOf<Int>()
        override suspend fun normalize(jpeg: ByteArray): ByteArray? {
            read += jpeg.size
            return if (jpeg[2] == 0.toByte()) null else jpeg + 9
        }
    }

    private val importScenarioUseCase = ImportScenarioUseCaseImpl(scenarioRepository = scenarioRepository, hintImageNormalizer = normalizer)

    private fun archiveOf(json: String, vararg extra: ZipEntry): ByteArray =
        ZipArchive.write(listOf(ZipEntry("scenario.json", json.encodeToByteArray())) + extra)

    private val withImage = """{ "format": "escapy-scenario", "version": 1, "title": "Le manoir", "hints": [{ "id": "map", "image": "hints/map.jpg" }] }"""
    private val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 1, 0xFF.toByte(), 0xD9.toByte())

    @Test
    fun `a scenario is exported under a file named after its title`() = runTest {
        // Given
        scenarioRepository.exported = StoredScenarioArchive(title = " Le manoir: hanté ! ", bytes = byteArrayOf(1, 2))
        val exportScenarioUseCase = ExportScenarioUseCaseImpl(scenarioRepository = scenarioRepository)

        // When
        val export = exportScenarioUseCase(scenarioId = "manor")

        // Then
        assertEquals(expected = "Le manoir hanté.zip", actual = export.fileName)
        assertContentEquals(expected = byteArrayOf(1, 2), actual = export.bytes)
        assertEquals(expected = "scenario.zip", actual = fileNameOf(title = "?!"))
    }

    @Test
    fun `a scenario gone is not exported`() = runTest {
        // When Then
        assertFailsWith<ScenarioNotFoundException> { ExportScenarioUseCaseImpl(scenarioRepository = scenarioRepository)(scenarioId = "gone") }
    }

    @Test
    fun `an archive is imported with its images normalized and tells the images left out`() = runTest {
        // Given
        scenarioRepository.droppedHintIds = listOf("map")

        // When
        val imported = importScenarioUseCase(archive = archiveOf(withImage, ZipEntry("hints/map.jpg", jpeg)))

        // Then
        assertEquals(expected = 1, actual = imported.droppedImageCount)
        assertEquals(expected = ImportedScenario(scenarioId = imported.scenarioId, droppedImageCount = 1), actual = imported)
        assertContentEquals(expected = jpeg + 9, actual = scenarioRepository.imported.single().images.getValue("map"))
        assertEquals(expected = listOf("import:Le manoir"), actual = scenarioRepository.calls)
    }

    @Test
    fun `a file that is no archive or a newer one or an unreadable image is refused before the server`() = runTest {
        // When Then
        assertFailsWith<InvalidScenarioArchiveException> { importScenarioUseCase(archive = "not a zip".encodeToByteArray()) }
        assertFailsWith<ScenarioArchiveTooNewException> { importScenarioUseCase(archive = archiveOf("""{ "format": "escapy-scenario", "version": 9 }""")) }
        assertFailsWith<InvalidScenarioArchiveException> {
            importScenarioUseCase(archive = archiveOf(withImage, ZipEntry("hints/map.jpg", byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0))))
        }
        assertEquals(expected = emptyList(), actual = scenarioRepository.calls)
    }

    @Test
    fun `what the server refuses in an archive is told as the archive and the limit as itself`() = runTest {
        // Given
        val archive = archiveOf("""{ "format": "escapy-scenario", "version": 1, "title": "Le manoir" }""")

        // When Then
        scenarioRepository.failure = FunctionFailureException(reason = "MISSION_INVALID")
        assertFailsWith<InvalidScenarioArchiveException> { importScenarioUseCase(archive = archive) }
        scenarioRepository.failure = FunctionFailureException(reason = "TOO_MANY_SCENARIOS")
        assertFailsWith<TooManyScenariosException> { importScenarioUseCase(archive = archive) }
    }
}
