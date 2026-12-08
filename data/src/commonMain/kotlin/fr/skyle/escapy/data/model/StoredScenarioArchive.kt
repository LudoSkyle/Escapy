package fr.skyle.escapy.data.model

/** A scenario exported as a zip archive, with its title, which names its file. */
class StoredScenarioArchive(
    val title: String,
    val bytes: ByteArray,
)
