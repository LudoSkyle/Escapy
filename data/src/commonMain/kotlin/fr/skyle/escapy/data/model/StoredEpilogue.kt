package fr.skyle.escapy.data.model

/** The epilogues of the scenario of a game, read once it is over: each maybe empty. */
data class StoredEpilogue(
    val won: String,
    val lost: String,
)
