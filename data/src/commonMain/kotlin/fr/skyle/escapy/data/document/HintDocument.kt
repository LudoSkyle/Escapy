package fr.skyle.escapy.data.document

import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable

/** games/{gameId}/hints/{hintId}: a hint the game master sent, read by every member. */
@Serializable
internal data class HintDocument(
    // TEXT; an image comes later, and an app leaves out a kind it does not know
    val type: String = "",
    val text: String = "",
    val sentAt: Timestamp? = null,
)
