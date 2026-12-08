package fr.skyle.escapy.data.document

import dev.gitlive.firebase.firestore.Timestamp
import fr.skyle.escapy.data.model.StoredHintTrigger
import kotlinx.serialization.Serializable

/** games/{gameId}/preparedHints/{hintId}: a hint prepared in the scenario of a game, for its game master. */
@Serializable
internal data class PreparedHintDocument(
    val text: String = "",
    val hasImage: Boolean = false,
    // The mission it helps with, if any: the hints of a mission are its tiers, in their order
    val missionId: String? = null,
    // What sends it on its own, if anything, and whether the game master cancelled that
    val trigger: HintTriggerDocument? = null,
    val triggerCancelled: Boolean = false,
    // Null until sent
    val sentAt: Timestamp? = null,
)

/**
 * What sends a prepared hint on its own: AFTER_PLAY or BEFORE_END with its [minutes], and maybe the
 * mission that holds it back once solved ([unlessMissionId]), AFTER_MISSION with its [missionId]. An
 * app reads a type it does not know as unknown, and keeps it as it is.
 */
@Serializable
internal data class HintTriggerDocument(
    val type: String = "",
    val minutes: Int? = null,
    val missionId: String? = null,
    val unlessMissionId: String? = null,
)

internal fun HintTriggerDocument.toStoredHintTrigger(): StoredHintTrigger =
    StoredHintTrigger(type = type, minutes = minutes, missionId = missionId, unlessMissionId = unlessMissionId)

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
