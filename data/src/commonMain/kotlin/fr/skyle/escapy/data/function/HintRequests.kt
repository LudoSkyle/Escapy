package fr.skyle.escapy.data.function

import kotlinx.serialization.Serializable

/** The data of sendHint: the hint, its id chosen by the app. */
@Serializable
internal data class SendHintRequest(
    val gameId: String,
    val hintId: String,
    val text: String,
    // The image was sent to Storage under the reserved id of the hint
    val hasImage: Boolean,
)

/** The data of deleteHint. */
@Serializable
internal data class HintRequest(
    val gameId: String,
    val hintId: String,
)
