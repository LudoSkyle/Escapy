package fr.skyle.escapy.data.model

/** An entry of the journal of a game, as written by the server: see JournalEventDocument. */
data class StoredJournalEntry(
    val id: String,
    val type: String,
    val missionId: String,
    val missionTitle: String,
    val userId: String?,
    val username: String?,
    val answer: String?,
    val correct: Boolean?,
    val cause: String?,
    val afterMissionTitle: String?,
    val keyword: String?,
    // The time of the server
    val atMs: Long?,
)
