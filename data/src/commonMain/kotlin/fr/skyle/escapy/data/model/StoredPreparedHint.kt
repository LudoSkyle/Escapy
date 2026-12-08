package fr.skyle.escapy.data.model

/** A hint prepared ahead: in a scenario, or in a game made from one, sent in one gesture. */
data class StoredPreparedHint(
    val id: String,
    val text: String,
    // Where its image is in Storage, for an image hint
    val imagePath: String?,
    // In a game: whether the game master sent it, or its trigger
    val isSent: Boolean,
    // The mission it helps with, if any
    val missionId: String? = null,
    // What sends it on its own, if anything, and in a game whether its game master cancelled that
    val trigger: StoredHintTrigger? = null,
    val isTriggerCancelled: Boolean = false,
)

/**
 * What sends a prepared hint on its own, as stored: its type, and its minutes or its mission, and the
 * mission that holds back a trigger of time once solved.
 */
data class StoredHintTrigger(
    val type: String,
    val minutes: Int?,
    val missionId: String?,
    val unlessMissionId: String? = null,
)
