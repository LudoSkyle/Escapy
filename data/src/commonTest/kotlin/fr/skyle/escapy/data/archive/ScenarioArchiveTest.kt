package fr.skyle.escapy.data.archive

import fr.skyle.escapy.data.exception.ArchiveTooNewException
import fr.skyle.escapy.data.exception.InvalidArchiveException
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ScenarioArchiveTest {

    private val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 1, 2, 3, 0xFF.toByte(), 0xD9.toByte())

    private val file = ScenarioArchiveFile(
        format = ScenarioArchive.FORMAT,
        version = ScenarioArchive.VERSION,
        title = "Le manoir",
        durationMinutes = 120,
        intro = "Minuit sonne.\nLa porte claque.",
        character = ArchiveCharacter(name = "Le gardien", avatarId = 12),
        missions = listOf(
            ArchiveMission(id = "safe", title = "Le coffre", type = "CODE", answers = listOf("0427"), trigger = ArchiveMissionTrigger(type = "ON_START"), maxAttempts = 3),
            ArchiveMission(id = "poster", title = "L'affiche", type = "QR", trigger = ArchiveMissionTrigger(type = "QR_SCAN"), solveQrToken = "ABCDEFGHIJKLMNOP"),
        ),
        hints = listOf(
            ArchiveHint(id = "first", text = "Sous le tapis", missionId = "safe", trigger = ArchiveHintTrigger(type = "AFTER_PLAY", minutes = 10)),
            ArchiveHint(id = "map", image = ScenarioArchive.imagePathOf("map")),
        ),
    )

    @Test
    fun `a scenario written in an archive is read back with its images`() {
        // When
        val archive = ScenarioArchive.decode(ScenarioArchive.encode(file = file, images = mapOf("map" to jpeg)))

        // Then
        assertEquals(expected = file, actual = archive.file)
        assertEquals(expected = setOf("map"), actual = archive.images.keys)
        assertContentEquals(expected = jpeg, actual = archive.images.getValue("map"))
    }

    @Test
    fun `the scenario json is written for a person to read and leaves out what is null`() {
        // When
        val text = ZipArchive.read(ScenarioArchive.encode(file = file, images = mapOf("map" to jpeg))).getValue(ScenarioArchive.SCENARIO_FILE).decodeToString()

        // Then
        assertTrue(text.contains("\n    \"title\": \"Le manoir\""), text)
        assertTrue(text.contains("\"image\": \"hints/map.jpg\""))
        assertTrue(!text.contains("unlockQrToken"))
        assertTrue(text.contains("\"maxAttempts\": 3"))
    }

    @Test
    fun `a file edited by hand reads with its unknown keys and its missing ones`() {
        // Given
        val json = """
            {
              "format": "escapy-scenario",
              "version": 1,
              "title": "Le manoir",
              "durationMinutes": 60,
              "notes": "for later",
              "missions": [{ "id": "safe", "title": "Le coffre", "type": "CODE", "answers": ["0427"], "trigger": { "type": "ON_START" } }]
            }
        """.trimIndent()

        // When
        val archive = ScenarioArchive.decode(ZipArchive.write(listOf(ZipEntry("scenario.json", json.encodeToByteArray()))))

        // Then
        assertEquals(expected = "Le manoir", actual = archive.title)
        assertEquals(expected = false, actual = archive.file.missions.single().isFinal)
        assertEquals(expected = null, actual = archive.file.missions.single().maxAttempts)
        assertEquals(expected = emptyList(), actual = archive.file.hints)
    }

    @Test
    fun `an archive of a newer version or of something else or missing an image is refused`() {
        // Given
        fun archiveOf(json: String, vararg extra: ZipEntry) = ZipArchive.write(listOf(ZipEntry("scenario.json", json.encodeToByteArray())) + extra)

        // When Then
        val tooNew = assertFailsWith<ArchiveTooNewException> { ScenarioArchive.decode(archiveOf("""{ "format": "escapy-scenario", "version": 2 }""")) }
        assertEquals(expected = 2, actual = tooNew.version)
        assertFailsWith<InvalidArchiveException> { ScenarioArchive.decode(archiveOf("""{ "format": "other", "version": 1 }""")) }
        assertFailsWith<InvalidArchiveException> { ScenarioArchive.decode(archiveOf("not json")) }
        assertFailsWith<InvalidArchiveException> {
            ScenarioArchive.decode(archiveOf("""{ "format": "escapy-scenario", "version": 1, "hints": [{ "id": "map", "image": "hints/map.jpg" }] }"""))
        }
        assertFailsWith<InvalidArchiveException> {
            ScenarioArchive.decode(
                archiveOf(
                    """{ "format": "escapy-scenario", "version": 1, "hints": [{ "id": "map", "image": "hints/map.jpg" }] }""",
                    ZipEntry("hints/map.jpg", "not a jpeg".encodeToByteArray()),
                ),
            )
        }
        assertFailsWith<InvalidArchiveException> { ScenarioArchive.decode(ZipArchive.write(listOf(ZipEntry("other.txt", byteArrayOf(1))))) }
    }
}
