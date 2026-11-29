package fr.skyle.escapy.data.document

import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable

/** games/{gameId}/preparedHints/{hintId}: a hint prepared in the scenario of a game, for its game master. */
@Serializable
internal data class PreparedHintDocument(
    val text: String = "",
    val hasImage: Boolean = false,
    // Null until sent
    val sentAt: Timestamp? = null,
)

/** games/{gameId}/hints/{hintId}: a hint the game master sent, read by every member. */
@Serializable
internal data class HintDocument(
    // TEXT or IMAGE; an app leaves out a kind it does not know
    val type: String = "",
    // For an image, a caption that may be empty
    val text: String = "",
    // Where the image is in Storage, for an image
    val imagePath: String? = null,
    val sentAt: Timestamp? = null,
)
