package fr.skyle.escapy.ui.screen.play

import fr.skyle.escapy.domain.model.GameEnd
import fr.skyle.escapy.domain.model.GameResult
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.domain.model.GameTimer
import fr.skyle.escapy.domain.model.IntroSound
import fr.skyle.escapy.domain.model.MissionState
import fr.skyle.escapy.fake.FakeSoundPlayer
import fr.skyle.escapy.fake.game
import fr.skyle.escapy.fake.mission
import fr.skyle.escapy.platform.sound.GameSound
import fr.skyle.escapy.platform.sound.SoundSettings
import fr.skyle.escapy.ui.screen.play.ui.GameSoundscape
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class GameSoundscapeTest {

    private val player = FakeSoundPlayer()
    private val settings = SoundSettings()
    private val soundscape = GameSoundscape(player = player, settings = settings)

    private val endsAt = Instant.fromEpochMilliseconds(10_000_000)

    private fun running(isMaster: Boolean = false, endsAt: Instant = this.endsAt) =
        game(isMaster = isMaster, status = GameStatus.RUNNING, timer = GameTimer(endsAt = endsAt, remaining = null, addedMinutes = 0))

    private fun withIntro(isMaster: Boolean = false) = running(isMaster = isMaster).copy(introSound = IntroSound.GONG)

    // A null result: a game ended before the game master chose its end
    private fun finished(result: GameResult?) =
        game(
            isMaster = false,
            status = GameStatus.FINISHED,
            timer = GameTimer(endsAt = null, remaining = Duration.ZERO, addedMinutes = 0),
            end = result?.let { gameResult -> GameEnd(result = gameResult, played = 60.minutes) },
        )

    @Test
    fun `the first read tells nothing and a mission solved afterwards has its chime`() {
        // Given
        soundscape.onGame(running())
        soundscape.onMissions(listOf(mission(id = "safe", state = MissionState.SOLVED), mission(id = "door")))

        // When
        soundscape.onMissions(listOf(mission(id = "safe", state = MissionState.SOLVED), mission(id = "door", state = MissionState.SOLVED)))

        // Then
        assertEquals(expected = listOf(GameSound.MISSION_SOLVED), actual = player.played)
    }

    @Test
    fun `the last final mission solved leaves its sound to the victory`() {
        // Given
        soundscape.onGame(running())
        soundscape.onMissions(listOf(mission(id = "door").copy(isFinal = true)))

        // When
        soundscape.onMissions(listOf(mission(id = "door", state = MissionState.SOLVED).copy(isFinal = true)))
        soundscape.onGame(finished(GameResult.WON))

        // Then
        assertEquals(expected = listOf(GameSound.VICTORY), actual = player.played)
    }

    @Test
    fun `the time up and a defeat have their sound and an end without a result none`() {
        // Given
        val lost = GameSoundscape(player = player, settings = settings)
        val unknown = GameSoundscape(player = player, settings = settings)
        soundscape.onGame(running())
        lost.onGame(running())
        unknown.onGame(running())

        // When
        soundscape.onGame(finished(GameResult.TIME_UP))
        lost.onGame(finished(GameResult.LOST))
        unknown.onGame(finished(null))

        // Then
        assertEquals(expected = listOf(GameSound.DEFEAT, GameSound.DEFEAT), actual = player.played)
    }

    @Test
    fun `the last minute is told once per end and again after added time`() {
        // Given
        soundscape.onGame(running())

        // When
        soundscape.onRemaining(remaining = 2.minutes)
        soundscape.onRemaining(remaining = 59.seconds)
        soundscape.onRemaining(remaining = 30.seconds)
        soundscape.onGame(running(endsAt = endsAt + 1.minutes))
        soundscape.onRemaining(remaining = 59.seconds)

        // Then
        assertEquals(expected = listOf(GameSound.LAST_MINUTE, GameSound.LAST_MINUTE), actual = player.played)
    }

    @Test
    fun `the game master and a player who muted the sounds hear none`() {
        // Given
        val master = GameSoundscape(player = player, settings = settings)
        master.onGame(running(isMaster = true))
        master.onMissions(listOf(mission(id = "safe")))
        settings.setMuted(true)
        soundscape.onGame(running())
        soundscape.onMissions(listOf(mission(id = "safe")))

        // When
        master.onMissions(listOf(mission(id = "safe", state = MissionState.SOLVED)))
        master.onRemaining(remaining = 30.seconds)
        soundscape.onMissions(listOf(mission(id = "safe", state = MissionState.SOLVED)))
        soundscape.onGame(finished(GameResult.TIME_UP))

        // Then
        assertTrue(player.played.isEmpty())
    }

    @Test
    fun `the intro of a launch waits for the game and plays once`() {
        // Given
        soundscape.onLaunched()

        // When
        soundscape.onGame(withIntro())
        soundscape.onLaunched()
        soundscape.onGame(withIntro())

        // Then
        assertEquals(expected = listOf(GameSound.INTRO_GONG), actual = player.played)
    }

    @Test
    fun `no intro plays without a launch nor for the game master`() {
        // Given
        val masterPlayer = FakeSoundPlayer()
        val master = GameSoundscape(player = masterPlayer, settings = SoundSettings())

        // When
        soundscape.onGame(withIntro())
        master.onLaunched()
        master.onGame(withIntro(isMaster = true))

        // Then
        assertTrue(player.played.isEmpty())
        assertTrue(masterPlayer.played.isEmpty())
    }

    @Test
    fun `each second of the count is heard by a player and not by the game master`() {
        // Given
        val masterPlayer = FakeSoundPlayer()
        val master = GameSoundscape(player = masterPlayer, settings = SoundSettings())
        soundscape.onGame(running())
        master.onGame(running(isMaster = true))

        // When
        soundscape.onCountdown()
        master.onCountdown()

        // Then
        assertEquals(expected = listOf(GameSound.COUNTDOWN), actual = player.played)
        assertTrue(masterPlayer.played.isEmpty())
    }
}
