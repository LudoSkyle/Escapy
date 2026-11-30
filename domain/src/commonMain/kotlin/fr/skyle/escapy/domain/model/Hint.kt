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

/** A hint prepared ahead: in a scenario, or in a game made from one, which its game master sends in one gesture. */
data class PreparedHint(
    val id: String,
    // For an image, a caption that may be empty
    val text: String,
    // Where the image is, for an image hint: read through LoadHintImageUseCase
    val imagePath: String?,
    // In a game: whether the game master sent it
    val isSent: Boolean,
)
