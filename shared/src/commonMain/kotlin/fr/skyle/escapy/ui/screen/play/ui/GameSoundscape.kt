package fr.skyle.escapy.ui.screen.play.ui

import fr.skyle.escapy.domain.model.Game
import fr.skyle.escapy.domain.model.GameResult
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.domain.model.Mission
import fr.skyle.escapy.domain.model.MissionState
import fr.skyle.escapy.platform.sound.GameSound
import fr.skyle.escapy.platform.sound.SoundPlayer
import fr.skyle.escapy.platform.sound.SoundSettings
import fr.skyle.escapy.platform.sound.sound
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * The sounds of a game for a player, from the state the screen reads: a mission solved, the last
 * minute, the victory or the time up, each second of the count at the launch, then the sound of the
 * intro of its scenario. The first read tells nothing, as for the hints: only what changes while the
 * player is in the game. The game master hears none, nor a player who muted them.
 */
internal class GameSoundscape(
    private val player: SoundPlayer,
    private val settings: SoundSettings,
) {

    private var game: Game? = null
    private var solvedMissionIds: Set<String>? = null

    // The end the last minute was told for: added time moves it, and the last minute is told again
    private var lastMinuteFor: Instant? = null

    private val isHeard: Boolean
        get() = game?.isMaster == false && !settings.isMuted.value

    // Whether the launch was told, and whether its intro waits for the game to be read
    private var isLaunched = false
    private var isIntroPending = false

    /**
     * The screen opened at the launch of the game, once: the sound of its intro plays as soon as the
     * game is read, if it has one.
     */
    fun onLaunched() {
        if (isLaunched) return
        isLaunched = true
        isIntroPending = true
        playPendingIntro()
    }

    /** A second of the count before the game, at its launch. */
    fun onCountdown() {
        if (isHeard) player.play(GameSound.COUNTDOWN)
    }

    private fun playPendingIntro() {
        val game = game ?: return
        if (!isIntroPending) return
        isIntroPending = false
        val sound = game.introSound?.sound ?: return
        if (isHeard) player.play(sound)
    }

    /** The game read again: its end, won or lost, has its sound; one ended before the game master chose its end has none. */
    fun onGame(game: Game) {
        val previous = this.game
        this.game = game
        playPendingIntro()
        if (previous == null || previous.status == GameStatus.FINISHED || game.status != GameStatus.FINISHED || !isHeard) return
        when (game.end?.result) {
            GameResult.WON -> player.play(GameSound.VICTORY)
            GameResult.TIME_UP, GameResult.LOST -> player.play(GameSound.DEFEAT)
            null -> Unit
        }
    }

    /**
     * The missions read again: one newly solved has its chime, unless it solves the last final mission
     * the player sees, whose victory comes with the game.
     */
    fun onMissions(missions: List<Mission>) {
        val solved = missions.filter { mission -> mission.state == MissionState.SOLVED }.mapTo(mutableSetOf()) { mission -> mission.id }
        val seen = solvedMissionIds
        solvedMissionIds = solved
        if (seen == null || !isHeard) return
        val fresh = missions.filter { mission -> mission.id in solved - seen }
        if (fresh.isEmpty()) return
        val finals = missions.filter { mission -> mission.isFinal }
        val wins = fresh.any { mission -> mission.isFinal } && finals.all { mission -> mission.state == MissionState.SOLVED }
        if (!wins) player.play(GameSound.MISSION_SOLVED)
    }

    /** The time left to a running game: the last minute is told once per end, even muted then. */
    fun onRemaining(remaining: Duration) {
        val game = game ?: return
        val endsAt = game.timer.endsAt ?: return
        if (game.status != GameStatus.RUNNING || remaining <= Duration.ZERO || remaining > LAST_MINUTE || lastMinuteFor == endsAt) return
        lastMinuteFor = endsAt
        if (isHeard) player.play(GameSound.LAST_MINUTE)
    }

    private companion object {
        val LAST_MINUTE = 60.seconds
    }
}
