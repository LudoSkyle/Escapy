package fr.skyle.escapy.data.function

import kotlinx.serialization.Serializable

/** The data of endGame: the game, and how its game master ends it, WON or LOST. */
@Serializable
internal data class EndGameRequest(
    val gameId: String,
    val result: String,
)
