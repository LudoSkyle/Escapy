package fr.skyle.escapy.domain.model

/** An entry of the journal of a game, for its game master: what happened to a mission, and when. */
data class JournalEntry(
    val id: String,
    // The time of the server
    val atMs: Long?,
    val missionId: String,
    val missionTitle: String,
    val event: JournalEvent,
)

sealed interface JournalEvent {
    // An answer sent by [user], right or wrong
    data class Answer(val user: JournalUser, val answer: String, val isCorrect: Boolean) : JournalEvent

    // The mission became visible to the players
    data class Unlocked(val cause: UnlockCause) : JournalEvent

    // The game master solved it in the place of the players
    data class Validated(val user: JournalUser) : JournalEvent

    // [user] scanned the QR code of a QR mission, which solved it
    data class QrScanned(val user: JournalUser) : JournalEvent

    // Its attempts ran out: it can no longer be solved, and the story goes on without it
    data object Closed : JournalEvent
}

/** Why a mission unlocked: its trigger, or the game master by hand. */
sealed interface UnlockCause {
    data object OnStart : UnlockCause

    data class AfterMission(val missionTitle: String) : UnlockCause

    data object Manual : UnlockCause

    // [user] wrote [keyword] in the chat
    data class ChatKeyword(val user: JournalUser, val keyword: String) : UnlockCause

    // [user] scanned the QR code that unlocks it
    data class QrScan(val user: JournalUser) : UnlockCause
}

data class JournalUser(
    val userId: String,
    val username: String,
    val isCurrentUser: Boolean,
)
