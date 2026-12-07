package fr.skyle.escapy.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

class GameRecapTest {

    private fun mission(
        id: String,
        state: MissionState,
        unlockedPlayed: Duration? = null,
        solvedPlayed: Duration? = null,
        wrongAnswerCount: Int = 0,
    ) = Mission(
        id = id,
        title = "Mission $id",
        statement = "Trouvez le code.",
        type = MissionType.CODE,
        codeLength = 4,
        isFinal = false,
        state = state,
        solver = null,
        answers = emptyList(),
        trigger = null,
        unlockedPlayed = unlockedPlayed,
        solvedPlayed = solvedPlayed,
        wrongAnswerCount = wrongAnswerCount,
    )

    @Test
    fun `the missions seen come in the order they unlocked with their time and wrong answers`() {
        // Given: written in another order, one still locked, two unlocked together
        val missions = listOf(
            mission(id = "late", state = MissionState.ACTIVE, unlockedPlayed = 30.minutes, wrongAnswerCount = 1),
            mission(id = "locked", state = MissionState.LOCKED),
            mission(id = "first", state = MissionState.SOLVED, unlockedPlayed = Duration.ZERO, solvedPlayed = 12.minutes, wrongAnswerCount = 3),
            mission(id = "second", state = MissionState.SOLVED, unlockedPlayed = Duration.ZERO, solvedPlayed = 20.minutes),
        )

        // When
        val recap = GameRecap.of(missions = missions, hintCount = 4, messageCount = 37)

        // Then
        assertEquals(
            expected = GameRecap(
                solvedMissionCount = 2,
                hintCount = 4,
                messageCount = 37,
                wrongAnswerCount = 4,
                missions = listOf(
                    MissionRecap(id = "first", title = "Mission first", isSolved = true, time = 12.minutes, wrongAnswerCount = 3),
                    MissionRecap(id = "second", title = "Mission second", isSolved = true, time = 20.minutes, wrongAnswerCount = 0),
                    MissionRecap(id = "late", title = "Mission late", isSolved = false, time = null, wrongAnswerCount = 1),
                ),
            ),
            actual = recap,
        )
    }

    @Test
    fun `a mission closed by its attempts is told apart from one left unsolved`() {
        // Given
        val missions = listOf(
            mission(id = "side", state = MissionState.CLOSED, unlockedPlayed = Duration.ZERO, wrongAnswerCount = 3),
            mission(id = "late", state = MissionState.ACTIVE, unlockedPlayed = 5.minutes),
        )

        // When
        val recap = GameRecap.of(missions = missions, hintCount = 0, messageCount = 0)

        // Then
        assertEquals(expected = 0, actual = recap.solvedMissionCount)
        assertEquals(expected = 3, actual = recap.wrongAnswerCount)
        assertEquals(
            expected = listOf(
                MissionRecap(id = "side", title = "Mission side", isSolved = false, isClosed = true, time = null, wrongAnswerCount = 3),
                MissionRecap(id = "late", title = "Mission late", isSolved = false, isClosed = false, time = null, wrongAnswerCount = 0),
            ),
            actual = recap.missions,
        )
    }

    @Test
    fun `a mission unlocked before the recap existed has no figures and hides the total of wrong answers`() {
        // Given
        val missions = listOf(
            mission(id = "old", state = MissionState.SOLVED, solvedPlayed = 15.minutes),
            mission(id = "new", state = MissionState.SOLVED, unlockedPlayed = 15.minutes, solvedPlayed = 25.minutes, wrongAnswerCount = 2),
        )

        // When
        val recap = GameRecap.of(missions = missions, hintCount = 0, messageCount = null)

        // Then: the missions without a time unlocked last
        assertEquals(
            expected = listOf(
                MissionRecap(id = "new", title = "Mission new", isSolved = true, time = 10.minutes, wrongAnswerCount = 2),
                MissionRecap(id = "old", title = "Mission old", isSolved = true, time = null, wrongAnswerCount = null),
            ),
            actual = recap.missions,
        )
        assertEquals(expected = null, actual = recap.wrongAnswerCount)
        assertEquals(expected = 2, actual = recap.solvedMissionCount)
    }
}
