package fr.skyle.escapy.data.model

/** A game in the list of a user: what their home screen shows of it. */
data class StoredGameEntry(
    val gameId: String,
    val title: String,
    val isMaster: Boolean,
    val masterUsername: String,
    val masterAvatarId: Int,
    val status: String,
    // Null in an entry written before the home screen showed them
    val durationMinutes: Int? = null,
    val playerCount: Int? = null,
    // Once the game is over, null in an entry written before its history was kept
    val result: String? = null,
    val finishedAtMs: Long? = null,
)
