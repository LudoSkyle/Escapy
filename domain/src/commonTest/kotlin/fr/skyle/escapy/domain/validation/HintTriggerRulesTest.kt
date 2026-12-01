package fr.skyle.escapy.domain.validation

import fr.skyle.escapy.domain.model.Game
import fr.skyle.escapy.domain.model.GameMember
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.domain.model.GameTimer
import fr.skyle.escapy.domain.model.HintTrigger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class HintTriggerRulesTest {

    private val endsAt = Instant.fromEpochMilliseconds(100_000_000)

    private fun game(status: GameStatus = GameStatus.RUNNING, addedMinutes: Int = 0) =
        Game(
            id = "game",
            title = "Le manoir",
            durationMinutes = 45,
            maxPlayers = null,
            master = GameMember(userId = "master", username = "Maître", avatarId = 3, isCurrentUser = true),
            playerCount = 1,
            joinCode = "ABC234",
            status = status,
            timer = GameTimer(endsAt = endsAt.takeIf { status == GameStatus.RUNNING }, remaining = 20.minutes, addedMinutes = addedMinutes),
            end = null,
            intro = null,
        )

    @Test
    fun `a trigger of time waits 1 to 180 minutes and a trigger of a mission follows one that exists`() {
        assertTrue(HintRules.isValidTrigger(trigger = HintTrigger.AfterPlay(minutes = 1), missionIds = emptyList()))
        assertTrue(HintRules.isValidTrigger(trigger = HintTrigger.BeforeEnd(minutes = 180), missionIds = emptyList()))
        assertFalse(HintRules.isValidTrigger(trigger = HintTrigger.AfterPlay(minutes = 0), missionIds = emptyList()))
        assertFalse(HintRules.isValidTrigger(trigger = HintTrigger.BeforeEnd(minutes = 181), missionIds = emptyList()))
        assertTrue(HintRules.isValidTrigger(trigger = HintTrigger.AfterMission(missionId = "safe"), missionIds = listOf("safe")))
        assertFalse(HintRules.isValidTrigger(trigger = HintTrigger.AfterMission(missionId = "other"), missionIds = listOf("safe")))
        assertFalse(HintRules.isValidTrigger(trigger = HintTrigger.Unknown, missionIds = listOf("safe")))
    }

    @Test
    fun `the minutes of play come from the time the game had and added time leaves them as they are`() {
        assertEquals(expected = endsAt - 35.minutes, actual = HintRules.dueAt(trigger = HintTrigger.AfterPlay(minutes = 10), game = game()))
        assertEquals(
            expected = endsAt - 45.minutes,
            actual = HintRules.dueAt(trigger = HintTrigger.AfterPlay(minutes = 10), game = game(addedMinutes = 10)),
        )
    }

    @Test
    fun `the minutes before the end come from the end`() {
        assertEquals(expected = endsAt - 5.minutes, actual = HintRules.dueAt(trigger = HintTrigger.BeforeEnd(minutes = 5), game = game(addedMinutes = 10)))
    }

    @Test
    fun `a game not running and a trigger of a mission have no time`() {
        assertNull(HintRules.dueAt(trigger = HintTrigger.BeforeEnd(minutes = 5), game = game(status = GameStatus.PAUSED)))
        assertNull(HintRules.dueAt(trigger = HintTrigger.AfterMission(missionId = "safe"), game = game()))
    }
}
