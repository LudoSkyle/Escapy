package fr.skyle.escapy.domain.validation

import fr.skyle.escapy.domain.model.Game
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.domain.model.HintTrigger
import fr.skyle.escapy.domain.model.PreparedHint
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The rules of a hint, the same the server checks (functions/src/game/hint.ts): the app checks them
 * to help the game master, the server decides.
 */
object HintRules {

    const val TEXT_MAX_LENGTH = 1000

    /** The largest image the Storage rules take; the app sends it compressed, far smaller. */
    const val IMAGE_MAX_BYTES = 3 * 1024 * 1024

    /** The minutes a trigger of time waits, from 1 to the longest game. */
    const val TRIGGER_MINUTES_MIN = 1
    const val TRIGGER_MINUTES_MAX = GameRules.DURATION_MAX_MINUTES

    /**
     * Whether a trigger may be saved: minutes in range and maybe a condition, or a mission; each
     * mission among [missionIds]. An unknown one never is.
     */
    fun isValidTrigger(trigger: HintTrigger, missionIds: Collection<String>): Boolean =
        when (trigger) {
            is HintTrigger.Timed -> trigger.minutes in TRIGGER_MINUTES_MIN..TRIGGER_MINUTES_MAX &&
                (trigger.unlessMissionId == null || trigger.unlessMissionId in missionIds)
            is HintTrigger.AfterMission -> trigger.missionId in missionIds
            HintTrigger.Unknown -> false
        }

    /**
     * Whether a prepared hint not sent yet may still go on its own in a game, as the server decides:
     * not without trigger, once cancelled, once the mission of its condition is solved ([solvedMissionIds]),
     * nor with a trigger of a newer version, which this app cannot tell.
     */
    fun mayGoOnItsOwn(hint: PreparedHint, solvedMissionIds: Set<String>): Boolean {
        val trigger = hint.trigger ?: return false
        if (hint.isSent || hint.isTriggerCancelled || trigger == HintTrigger.Unknown) return false
        return trigger !is HintTrigger.Timed || trigger.unlessMissionId !in solvedMissionIds
    }

    /**
     * When a trigger of time comes in a running game, by the clock of the server, as the server
     * counts it: the minutes of play from the time the game had and has left, the minutes before the
     * end from the time left. Null for a trigger of a mission, or a game not running.
     */
    fun dueAt(trigger: HintTrigger, game: Game): Instant? {
        if (game.status != GameStatus.RUNNING) return null
        val endsAt = game.timer.endsAt ?: return null
        return when (trigger) {
            is HintTrigger.AfterPlay -> endsAt - (game.durationMinutes + game.timer.addedMinutes - trigger.minutes).minutes
            is HintTrigger.BeforeEnd -> endsAt - trigger.minutes.minutes
            is HintTrigger.AfterMission, HintTrigger.Unknown -> null
        }
    }

    /** 1 to 1000 characters once trimmed, counted as the server counts them: by code point. */
    fun isValidText(text: String): Boolean {
        val trimmed = text.trim()
        return trimmed.isNotEmpty() && trimmed.codePointCount() <= TEXT_MAX_LENGTH
    }

    /** The caption of an image: 1000 characters at most, and may be empty. */
    fun isValidCaption(text: String): Boolean = text.trim().codePointCount() <= TEXT_MAX_LENGTH

    // An emoji outside the basic plane is two Chars and one code point
    private fun String.codePointCount(): Int =
        length - indices.count { index -> this[index].isLowSurrogate() && index > 0 && this[index - 1].isHighSurrogate() }
}
