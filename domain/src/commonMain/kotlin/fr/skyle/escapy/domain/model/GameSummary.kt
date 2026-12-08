package fr.skyle.escapy.domain.model

import kotlin.time.Instant

/** A game in the list of the user, on their home screen: its title, who runs it, and whether it is them. */
data class GameSummary(
    val gameId: String,
    val title: String,
    val isMaster: Boolean,
    val masterUsername: String,
    val masterAvatarId: Int,
    val status: GameStatus,
    // Null for a game listed before the home screen showed them
    val durationMinutes: Int? = null,
    val playerCount: Int? = null,
    // Once the game is over: null for a game that ended before its history was kept
    val result: GameResult? = null,
    val finishedAt: Instant? = null,
)
