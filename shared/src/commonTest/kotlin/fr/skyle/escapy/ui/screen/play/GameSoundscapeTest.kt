package fr.skyle.escapy.ui.screen.play

import fr.skyle.escapy.domain.model.GameAmbience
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
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class GameSoundscapeTest {

    private val player = FakeSoundPlayer()
    private val settings = SoundSettings()
    private var introsPlayed = 0
    private val soundscape = GameSoundscape(player = player, settings = settings, onIntroPlayed = { introsPlayed += 1 })

    private val endsAt = Instant.fromEpochMilliseconds(10_000_000)

    private fun running(isMaster: Boolean = false, endsAt: Instant = this.endsAt) =
        game(isMaster = isMaster, status = GameStatus.RUNNING, timer = GameTimer(endsAt = endsAt, remaining = null, addedMinutes = 0))

    private fun withSounds(
        status: GameStatus = GameStatus.RUNNING,
        isMaster: Boolean = false,
        ambience: GameAmbience? = GameAmbience.TENSION,
        introSound: IntroSound? = IntroSound.GONG,
    ) = running(isMaster = isMaster).copy(status = status, ambience = ambience, introSound = introSound)

    private fun finished(result: GameResult) =
        game(
            isMaster = false,
            status = GameStatus.FINISHED,
            timer = GameTimer(endsAt = null, remaining = Duration.ZERO, addedMinutes = 0),
            end = GameEnd(result = result, played = 60.minutes),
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
    fun `the time up has its sound and an end by the game master none`() {
        // Given
        val other = GameSoundscape(player = player, settings = settings)
        soundscape.onGame(running())
        other.onGame(running())

        // When
        soundscape.onGame(finished(GameResult.TIME_UP))
        other.onGame(finished(GameResult.ENDED_BY_MASTER))

        // Then
        assertEquals(expected = listOf(GameSound.DEFEAT), actual = player.played)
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
    fun `the ambience loops while the game runs and stops in pause and at the end`() {
        // Given
        soundscape.onGame(withSounds())
        val running = player.loop

        // When
        soundscape.onGame(withSounds(status = GameStatus.PAUSED))
        val paused = player.loop
        soundscape.onGame(withSounds())
        val resumed = player.loop
        soundscape.onGame(withSounds(status = GameStatus.FINISHED))

        // Then
        assertEquals(expected = GameSound.AMBIENCE_TENSION, actual = running)
        assertNull(paused)
        assertEquals(expected = GameSound.AMBIENCE_TENSION, actual = resumed)
        assertNull(player.loop)
    }

    @Test
    fun `the intro of a launch waits for the game and the ambience waits for the intro`() {
        // Given
        soundscape.onLaunched()

        // When
        soundscape.onGame(withSounds())
        val duringIntro = player.loop
        soundscape.releaseAmbience()

        // Then
        assertEquals(expected = listOf(GameSound.INTRO_GONG), actual = player.played)
        assertEquals(expected = 1, actual = introsPlayed)
        assertNull(duringIntro)
        assertEquals(expected = GameSound.AMBIENCE_TENSION, actual = player.loop)
    }

    @Test
    fun `a launch told again plays no intro twice`() {
        // Given
        soundscape.onGame(withSounds())
        soundscape.onLaunched()
        soundscape.releaseAmbience()

        // When
        soundscape.onLaunched()
        soundscape.onGame(withSounds())

        // Then
        assertEquals(expected = listOf(GameSound.INTRO_GONG), actual = player.played)
        assertEquals(expected = GameSound.AMBIENCE_TENSION, actual = player.loop)
    }

    @Test
    fun `a launch without a sound of intro leaves the ambience at once`() {
        // Given
        soundscape.onLaunched()

        // When
        soundscape.onGame(withSounds(introSound = null))

        // Then
        assertTrue(player.played.isEmpty())
        assertEquals(expected = 0, actual = introsPlayed)
        assertEquals(expected = GameSound.AMBIENCE_TENSION, actual = player.loop)
    }

    @Test
    fun `muting stops the ambience and the game master hears none`() {
        // Given
        val masterPlayer = FakeSoundPlayer()
        val master = GameSoundscape(player = masterPlayer, settings = SoundSettings())
        soundscape.onGame(withSounds())

        // When
        settings.setMuted(true)
        soundscape.onMuteChanged()
        val muted = player.loop
        settings.setMuted(false)
        soundscape.onMuteChanged()
        master.onLaunched()
        master.onGame(withSounds(isMaster = true))

        // Then
        assertNull(muted)
        assertEquals(expected = GameSound.AMBIENCE_TENSION, actual = player.loop)
        assertNull(masterPlayer.loop)
        assertTrue(masterPlayer.played.isEmpty())
    }

    @Test
    fun `a game left stops its ambience`() {
        // Given
        soundscape.onGame(withSounds())

        // When
        soundscape.stop()

        // Then
        assertNull(player.loop)
    }
}
