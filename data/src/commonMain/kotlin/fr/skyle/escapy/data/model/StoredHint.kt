package fr.skyle.escapy.data.model

/** A hint the game master sent to the players of a game. */
data class StoredHint(
    val id: String,
    val type: String,
    val text: String,
    // Where the image is in Storage, for an image hint
    val imagePath: String?,
    // The time of the server
    val sentAtMs: Long?,
)
