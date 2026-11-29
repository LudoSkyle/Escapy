package fr.skyle.escapy.ui.main.navigation

import kotlinx.serialization.Serializable

/** Where a mission being written belongs: a game, or a scenario prepared ahead. */
@Serializable
sealed interface MissionTarget {

    @Serializable
    data class Game(val gameId: String) : MissionTarget

    @Serializable
    data class Scenario(val scenarioId: String) : MissionTarget
}
