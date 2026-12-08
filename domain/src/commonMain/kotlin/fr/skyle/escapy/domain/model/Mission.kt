package fr.skyle.escapy.domain.model

import kotlin.time.Duration

/**
 * A mission of a game. A player sees it once unlocked, without its answers nor its trigger; the
 * game master sees every mission, with both.
 */
data class Mission(
    val id: String,
    val title: String,
    val statement: String,
    val type: MissionType,
    // The number of digits of a code, null for a text
    val codeLength: Int?,
    val isFinal: Boolean,
    val state: MissionState,
    // Who solved it, once solved: a player, or the game master in their place
    val solver: MissionSolver?,
    // For the game master only: empty for a player
    val answers: List<String>,
    // For the game master only: null for a player
    val trigger: MissionTrigger?,
    // For the game master only, null for a player: what the QR code that solves a QR mission holds
    val solveQrCode: String? = null,
    // For the game master only, null for a player: what the QR code that unlocks it holds, for a
    // mission its scan triggers
    val unlockQrCode: String? = null,
    // For the recap at the end: the time played when it unlocked and when it was solved, pauses left
    // out, null for a mission unlocked before the recap existed; and the wrong answers sent to it
    val unlockedPlayed: Duration? = null,
    val solvedPlayed: Duration? = null,
    val wrongAnswerCount: Int = 0,
    // The wrong answers it takes at most before it closes, null for no limit
    val maxAttempts: Int? = null,
) {
    /** The attempts the players have left, null without a limit: never below zero. */
    val attemptsLeft: Int?
        get() = maxAttempts?.let { limit -> (limit - wrongAnswerCount).coerceAtLeast(0) }
}

enum class MissionType {
    // Digits of a fixed length, on a combination lock
    CODE,

    // A word or a sentence, compared without case, accents nor extra spaces
    TEXT,

    // The scan of its QR code, printed and hidden by the game master: nothing to write
    QR,

    // A type of a newer version of the app: shown, never answered nor changed here
    UNKNOWN,
}

enum class MissionState {
    // The players do not see it yet
    LOCKED,
    ACTIVE,
    SOLVED,

    // Its attempts ran out: it can no longer be solved, and the story goes on without it
    CLOSED,
}

data class MissionSolver(
    val userId: String,
    val username: String,
    val isCurrentUser: Boolean,
)

/** What makes a mission visible to the players. */
sealed interface MissionTrigger {
    // When the game master unlocks it
    data object Manual : MissionTrigger

    // When the game starts
    data object OnStart : MissionTrigger

    // When the mission [missionId] is solved
    data class AfterMission(val missionId: String) : MissionTrigger

    // When a player writes one of [keywords] in the chat, while the game runs
    data class ChatKeyword(val keywords: List<String>) : MissionTrigger

    // When a member scans the QR code that unlocks it, while the game runs
    data object QrScan : MissionTrigger

    // A trigger of a newer version of the app: shown, never changed here
    data object Unknown : MissionTrigger
}

/** What the scan of the QR code of a mission did, and to which mission. */
data class QrScan(
    val result: QrScanResult,
    val missionId: String,
    val missionTitle: String,
)

enum class QrScanResult {
    SOLVED,
    UNLOCKED,

    // Scanned before: nothing more happened
    ALREADY_SOLVED,
    ALREADY_UNLOCKED,
}

/** A mission as the game master writes it: [missionId] is null for a new one. */
data class MissionDraft(
    val missionId: String?,
    val title: String,
    val statement: String,
    val type: MissionType,
    val answers: List<String>,
    val trigger: MissionTrigger,
    val isFinal: Boolean,
    // The wrong answers it takes at most before it closes, null for no limit
    val maxAttempts: Int? = null,
)
