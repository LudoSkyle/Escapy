package fr.skyle.escapy.data.model

/** A scenario of the user, its missions in their order. */
data class StoredScenario(
    val id: String,
    val title: String,
    val durationMinutes: Int,
    // The hints a game made from it may send at most, null for none
    val hintLimit: Int? = null,
    // The ambience of its games and the sound of their intro: ids of the app, maybe unknown
    val ambience: String? = null,
    val introSound: String? = null,
    val intro: String,
    val missions: List<StoredMission>,
    val hints: List<StoredPreparedHint>,
    // When it expires, by the clock of the server
    val expiresAtMs: Long?,
)
