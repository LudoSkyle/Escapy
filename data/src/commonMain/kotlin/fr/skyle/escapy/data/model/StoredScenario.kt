package fr.skyle.escapy.data.model

/** A scenario of the user, its missions in their order. */
data class StoredScenario(
    val id: String,
    val title: String,
    val durationMinutes: Int,
    val intro: String,
    val missions: List<StoredMission>,
    val hints: List<StoredPreparedHint>,
    // When it expires, by the clock of the server
    val expiresAtMs: Long?,
)
