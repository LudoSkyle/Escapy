package fr.skyle.escapy.data.model

/** A scenario of the user, its missions in their order. */
data class StoredScenario(
    val id: String,
    val title: String,
    val durationMinutes: Int,
    // The hints a game made from it may send at most, null for none
    val hintLimit: Int? = null,
    // The sound of the intro of its games: an id of the app, maybe unknown
    val introSound: String? = null,
    val intro: String,
    // Shown at the end of its games, after a victory or a defeat; maybe empty
    val epilogueWon: String = "",
    val epilogueLost: String = "",
    // Who speaks to the players in place of the game master, if anyone
    val character: StoredCharacter? = null,
    val missions: List<StoredMission>,
    val hints: List<StoredPreparedHint>,
    // When it expires, by the clock of the server
    val expiresAtMs: Long?,
)
