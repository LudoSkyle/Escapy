package fr.skyle.escapy.domain.model

/** A scenario exported: a zip archive, with the name to give its file. */
class ScenarioExport(
    val fileName: String,
    val bytes: ByteArray,
)

/** A scenario imported, and the image hints left out, their image not sent. */
data class ImportedScenario(
    val scenarioId: String,
    val droppedImageCount: Int,
)
