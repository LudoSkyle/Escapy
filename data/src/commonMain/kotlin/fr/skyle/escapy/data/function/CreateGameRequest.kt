package fr.skyle.escapy.data.function

import kotlinx.serialization.Serializable

/**
 * The data of createGame: no maximum (null) lets in as many players as the server allows; a scenario
 * of the user gives the game a copy of its missions and intro.
 */
@Serializable
internal data class CreateGameRequest(
    val title: String,
    val durationMinutes: Int,
    val maxPlayers: Int?,
    // The hints the game may send at most, null for none
    val hintLimit: Int?,
    val scenarioId: String? = null,
)
