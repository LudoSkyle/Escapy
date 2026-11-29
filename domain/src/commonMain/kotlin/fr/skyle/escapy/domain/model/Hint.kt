package fr.skyle.escapy.domain.model

/** A hint the game master sent to the players of a game: a text, or an image with a caption. */
data class Hint(
    val id: String,
    // For an image, a caption that may be empty
    val text: String,
    // Where the image is, for an image hint: read through LoadHintImageUseCase
    val imagePath: String?,
    // The time of the server
    val sentAtMs: Long?,
)
