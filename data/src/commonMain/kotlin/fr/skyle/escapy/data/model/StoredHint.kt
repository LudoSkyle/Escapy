package fr.skyle.escapy.data.model

/** A hint the game master sent to the players of a game. */
data class StoredHint(
    val id: String,
    val type: String,
    val text: String,
    // The time of the server
    val sentAtMs: Long?,
)
