package fr.skyle.escapy.ui.core.game

import androidx.compose.runtime.Composable
import fr.skyle.escapy.domain.model.GameResult
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.duration_hours
import fr.skyle.escapy.resources.duration_hours_minutes
import fr.skyle.escapy.resources.duration_minutes
import fr.skyle.escapy.resources.duration_spoken_hours
import fr.skyle.escapy.resources.duration_spoken_minutes
import fr.skyle.escapy.resources.duration_spoken_seconds
import fr.skyle.escapy.resources.game_players
import fr.skyle.escapy.resources.game_players_of_max
import fr.skyle.escapy.resources.game_result_lost
import fr.skyle.escapy.resources.game_result_time_up
import fr.skyle.escapy.resources.game_result_won
import fr.skyle.escapy.resources.game_status_finished
import fr.skyle.escapy.resources.game_status_paused
import fr.skyle.escapy.resources.game_status_running
import fr.skyle.escapy.resources.game_status_waiting
import fr.skyle.escapy.resources.member_deleted
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration

/** How a game ended, in a word: a victory, the time up, a defeat. */
@Composable
fun resultText(result: GameResult): String =
    when (result) {
        GameResult.WON -> stringResource(Res.string.game_result_won)
        GameResult.TIME_UP -> stringResource(Res.string.game_result_time_up)
        GameResult.LOST -> stringResource(Res.string.game_result_lost)
    }

/**
 * The name of a member of a game, as the others see it: a deleted account keeps no name in the games
 * it was in (ADR-0008), and reads as a deleted player.
 */
@Composable
fun memberName(username: String): String =
    username.ifBlank { stringResource(Res.string.member_deleted) }

/** A duration as people say it: "45 min", "1 h", "1 h 30". */
@Composable
fun durationText(minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0 -> stringResource(Res.string.duration_minutes, minutes)
        rest == 0 -> stringResource(Res.string.duration_hours, hours)
        // Compose Resources replace %1$d and %1$s only, without a width: the minutes come padded
        else -> stringResource(Res.string.duration_hours_minutes, hours, rest.toString().padStart(2, '0'))
    }
}

/** How many players a game has, and its maximum when the game master set one. */
@Composable
fun playersText(playerCount: Int, maxPlayers: Int?): String =
    if (maxPlayers == null) {
        pluralStringResource(Res.plurals.game_players, playerCount, playerCount)
    } else {
        pluralStringResource(Res.plurals.game_players_of_max, playerCount, playerCount, maxPlayers)
    }

/** Where a game is, for a list: waiting for its players, running, paused or over. */
@Composable
fun gameStatusText(status: GameStatus): String =
    when (status) {
        GameStatus.WAITING -> stringResource(Res.string.game_status_waiting)
        GameStatus.RUNNING -> stringResource(Res.string.game_status_running)
        GameStatus.PAUSED -> stringResource(Res.string.game_status_paused)
        GameStatus.FINISHED -> stringResource(Res.string.game_status_finished)
    }

/** A timer as a clock shows it: "04:59", "1:02:03". A part of a second counts as a whole one. */
fun timerText(duration: Duration): String {
    val (hours, minutes, seconds) = timerParts(duration = duration)
    val minutesAndSeconds = "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    return if (hours > 0) "$hours:$minutesAndSeconds" else minutesAndSeconds
}

/**
 * A timer as a screen reader says it, "4 minutes 59 seconds", rather than "4 colon 59". The parts at
 * zero are left out, except the seconds of a timer at zero.
 */
@Composable
fun timerSpokenText(duration: Duration): String {
    val (hours, minutes, seconds) = timerParts(duration = duration)
    return buildList {
        if (hours > 0) add(pluralStringResource(Res.plurals.duration_spoken_hours, hours.toInt(), hours.toInt()))
        if (minutes > 0) add(pluralStringResource(Res.plurals.duration_spoken_minutes, minutes.toInt(), minutes.toInt()))
        if (seconds > 0 || (hours == 0L && minutes == 0L)) {
            add(pluralStringResource(Res.plurals.duration_spoken_seconds, seconds.toInt(), seconds.toInt()))
        }
    }.joinToString(" ")
}

// The hours, minutes and seconds of a timer; a part of a second counts as a whole one
private fun timerParts(duration: Duration): Triple<Long, Long, Long> {
    val totalSeconds = (duration.inWholeMilliseconds + 999).coerceAtLeast(0) / 1000
    return Triple(totalSeconds / 3600, (totalSeconds % 3600) / 60, totalSeconds % 60)
}
