package fr.skyle.escapy.domain.model

/** A hint the game master sent to the players of a game: a text for now. */
data class Hint(
    val id: String,
    val text: String,
    // The time of the server
    val sentAtMs: Long?,
)
