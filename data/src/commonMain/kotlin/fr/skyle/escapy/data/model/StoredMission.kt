package fr.skyle.escapy.data.model

/** A mission of a game: as the players see it, or, for the game master, with its answers and trigger. */
data class StoredMission(
    val id: String,
    val title: String,
    val statement: String,
    val type: String,
    val codeLength: Int?,
    val isFinal: Boolean,
    val state: String,
    val solverId: String?,
    val solverUsername: String?,
    // For the game master only: empty for a player
    val answers: List<String>,
    val triggerType: String?,
    val triggerMissionId: String?,
    val triggerKeywords: List<String>,
    // For the game master only, null for a player: the token of the QR code that solves a QR mission,
    // and of the one that unlocks a mission its scan triggers
    val solveQrToken: String? = null,
    val unlockQrToken: String? = null,
    // For the recap at the end: the time played when it unlocked and when it was solved, missing for a
    // mission unlocked before the recap existed, and the wrong answers sent to it
    val unlockedPlayedMs: Long? = null,
    val solvedPlayedMs: Long? = null,
    val wrongAnswerCount: Int = 0,
    // The wrong answers it takes at most before it closes, null for no limit
    val maxAttempts: Int? = null,
)
