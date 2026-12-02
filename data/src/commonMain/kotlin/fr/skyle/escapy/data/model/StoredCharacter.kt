package fr.skyle.escapy.data.model

/** The character of a scenario and of its games: who speaks to the players in place of the game master. */
data class StoredCharacter(
    val name: String,
    val avatarId: Int,
)
