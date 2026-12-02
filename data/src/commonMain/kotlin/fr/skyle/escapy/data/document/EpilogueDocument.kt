package fr.skyle.escapy.data.document

import kotlinx.serialization.Serializable

/**
 * games/{gameId}/story/epilogue: the epilogues of the scenario of a game, read by its game master at
 * any time and by its players once it is over.
 */
@Serializable
internal data class EpilogueDocument(
    val won: String = "",
    val lost: String = "",
)
