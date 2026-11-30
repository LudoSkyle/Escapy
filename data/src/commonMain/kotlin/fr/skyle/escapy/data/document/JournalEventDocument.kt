package fr.skyle.escapy.data.document

import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable

/**
 * games/{gameId}/events/{eventId}: an entry of the journal, read by the game master only. ANSWER
 * holds [user], [answer] and [correct]; MISSION_UNLOCKED its [cause] (ON_START, AFTER_MISSION with
 * [afterMissionTitle], MANUAL, CHAT_KEYWORD with [user] and [keyword]); MISSION_VALIDATED its [user].
 */
@Serializable
internal data class JournalEventDocument(
    val type: String = "",
    val missionId: String = "",
    val missionTitle: String = "",
    val user: SolverDocument? = null,
    val answer: String? = null,
    val correct: Boolean? = null,
    val cause: String? = null,
    val afterMissionTitle: String? = null,
    val keyword: String? = null,
    val at: Timestamp? = null,
)
