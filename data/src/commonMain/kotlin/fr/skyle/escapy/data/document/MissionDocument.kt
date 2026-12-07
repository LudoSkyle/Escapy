package fr.skyle.escapy.data.document

import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable

/** games/{gameId}/missions/{missionId}: a mission as the players see it, never an answer. */
@Serializable
internal data class MissionDocument(
    val title: String = "",
    val statement: String = "",
    val type: String = "",
    val codeLength: Int? = null,
    val isFinal: Boolean = false,
    val state: String = "",
    val createdAt: Timestamp? = null,
    val solvedBy: SolverDocument? = null,
    // For the recap at the end: the time played when it unlocked and when it was solved, missing for a
    // mission unlocked before the recap existed, and the wrong answers sent to it
    val unlockedPlayedMs: Long? = null,
    val solvedPlayedMs: Long? = null,
    val wrongAnswerCount: Int = 0,
    // The wrong answers it takes at most before it closes, null for no limit
    val maxAttempts: Int? = null,
)

/** games/{gameId}/masterMissions/{missionId}: a mission as the game master wrote it, answers included. */
@Serializable
internal data class MasterMissionDocument(
    val title: String = "",
    val statement: String = "",
    val type: String = "",
    val answers: List<String> = emptyList(),
    val codeLength: Int? = null,
    val trigger: TriggerDocument = TriggerDocument(),
    val isFinal: Boolean = false,
    val state: String = "",
    val createdAt: Timestamp? = null,
    val solvedBy: SolverDocument? = null,
    // The QR code that solves a QR mission, and the one that unlocks a mission its scan triggers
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

/** Who solved a mission: a player, or the game master in their place. */
@Serializable
internal data class SolverDocument(
    val userId: String = "",
    val username: String = "",
)

/**
 * What makes a mission visible: MANUAL, ON_START, AFTER_MISSION with the mission it follows, or
 * CHAT_KEYWORD with the words a player writes in the chat.
 */
@Serializable
internal data class TriggerDocument(
    val type: String = "MANUAL",
    val missionId: String? = null,
    val keywords: List<String> = emptyList(),
)
