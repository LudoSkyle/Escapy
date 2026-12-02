package fr.skyle.escapy.data.model

/** A game as Firestore keeps it: readable by its members only. */
data class StoredGame(
    val id: String,
    val title: String,
    val durationMinutes: Int,
    // Null when the game master set none: the server lets in up to its own limit
    val maxPlayers: Int?,
    val status: String,
    val masterId: String,
    val master: StoredMember,
    val playerCount: Int,
    val joinCode: String,
    // When the timer of a running game reaches zero, by the clock of the server
    val endsAtMs: Long?,
    // The time left to a paused game, or to a finished one
    val remainingMs: Long?,
    val addedMinutes: Int,
    val result: String?,
    val playedMs: Long?,
    // The intro of the scenario of the game, shown once it started; null otherwise
    val intro: String?,
    // The hints the game may send at most, null for none, and those it sent and kept
    val hintLimit: Int? = null,
    val sentHintCount: Int = 0,
    // The sound of the intro of its scenario: an id of the app, maybe of a newer version
    val introSound: String? = null,
    // The character of its scenario, who speaks to the players in place of the game master
    val character: StoredCharacter? = null,
)

/** A member of a game: their id, and the name and avatar copied from their profile. */
data class StoredMember(
    val userId: String,
    val username: String,
    val avatarId: Int,
)
