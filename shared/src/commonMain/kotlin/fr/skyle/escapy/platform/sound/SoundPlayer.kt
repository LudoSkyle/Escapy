package fr.skyle.escapy.platform.sound

import fr.skyle.escapy.domain.model.IntroSound
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A sound of the app, made by scripts/generate_sounds.py, in the Compose resources: an effect of the
 * game, a second of the count before the game, or a sound of the intro.
 */
enum class GameSound(val file: String) {
    MISSION_SOLVED("files/sounds/mission_solved.m4a"),
    LAST_MINUTE("files/sounds/last_minute.m4a"),
    VICTORY("files/sounds/victory.m4a"),
    DEFEAT("files/sounds/defeat.m4a"),
    COUNTDOWN("files/sounds/countdown.m4a"),
    INTRO_GONG("files/sounds/intro_gong.m4a"),
    INTRO_SUSPENSE("files/sounds/intro_suspense.m4a"),
    INTRO_BELLS("files/sounds/intro_bells.m4a"),
}

/** The sound of an intro. */
val IntroSound.sound: GameSound
    get() = when (this) {
        IntroSound.GONG -> GameSound.INTRO_GONG
        IntroSound.SUSPENSE -> GameSound.INTRO_SUSPENSE
        IntroSound.BELLS -> GameSound.INTRO_BELLS
    }

/**
 * Plays the sounds of a game on the phone of a player, each once, over what plays. A silenced phone
 * keeps quiet, and so does an app in the background.
 */
interface SoundPlayer {

    /** Plays [sound] once. */
    fun play(sound: GameSound)
}

/**
 * Whether the player muted the sounds of the game on their phone, for as long as the app runs: one
 * choice for every game, which the screen of a game changes.
 */
class SoundSettings {

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    fun setMuted(isMuted: Boolean) {
        _isMuted.value = isMuted
    }
}
