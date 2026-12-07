package fr.skyle.escapy.domain.model

import kotlin.time.Duration

/**
 * The figures of a finished game, the same for its game master and its players: both read the
 * missions the players saw, the hints sent and the messages of the chat.
 */
data class GameRecap(
    val solvedMissionCount: Int,
    val hintCount: Int,
    // Null when it could not be counted
    val messageCount: Int?,
    // Null when a mission was unlocked before the recap existed: its wrong answers were not counted
    val wrongAnswerCount: Int?,
    // The missions the players saw, in the order they unlocked
    val missions: List<MissionRecap>,
) {
    companion object {
        /**
         * The recap of a game from its [missions] (the locked ones, which only the game master sees,
         * left out), the [hintCount] hints sent and the [messageCount] messages of its chat.
         */
        fun of(missions: List<Mission>, hintCount: Int, messageCount: Int?): GameRecap {
            val seen = missions
                .filter { mission -> mission.state != MissionState.LOCKED }
                // Stable: the missions unlocked together keep the order they were written in
                .sortedBy { mission -> mission.unlockedPlayed ?: Duration.INFINITE }
            val recaps = seen.map { mission ->
                val unlockedPlayed = mission.unlockedPlayed
                val solvedPlayed = mission.solvedPlayed
                MissionRecap(
                    id = mission.id,
                    title = mission.title,
                    isSolved = mission.state == MissionState.SOLVED,
                    isClosed = mission.state == MissionState.CLOSED,
                    time = if (unlockedPlayed != null && solvedPlayed != null) {
                        (solvedPlayed - unlockedPlayed).coerceAtLeast(Duration.ZERO)
                    } else {
                        null
                    },
                    wrongAnswerCount = mission.wrongAnswerCount.takeIf { unlockedPlayed != null },
                )
            }
            return GameRecap(
                solvedMissionCount = recaps.count { recap -> recap.isSolved },
                hintCount = hintCount,
                messageCount = messageCount,
                wrongAnswerCount = if (recaps.all { recap -> recap.wrongAnswerCount != null }) {
                    recaps.sumOf { recap -> recap.wrongAnswerCount ?: 0 }
                } else {
                    null
                },
                missions = recaps,
            )
        }
    }
}

/** A mission of a finished game, as the players saw it. */
data class MissionRecap(
    val id: String,
    val title: String,
    val isSolved: Boolean,
    // Its attempts ran out before it was solved
    val isClosed: Boolean = false,
    // The time played from its unlocking to its solving, pauses left out; null when not solved, or
    // unlocked before the recap existed
    val time: Duration?,
    // Null when unlocked before the recap existed
    val wrongAnswerCount: Int?,
)
