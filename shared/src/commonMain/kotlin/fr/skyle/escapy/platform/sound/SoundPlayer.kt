package fr.skyle.escapy.platform.sound

import fr.skyle.escapy.domain.model.GameAmbience
import fr.skyle.escapy.domain.model.IntroSound
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A sound of the app, made by scripts/generate_sounds.py, in the Compose resources: an effect of the
 * game, an ambience played in a loop, or a sound of the intro. The loops are in WAV: AAC adds silence
 * at the start of a file, which a loop would play at each turn.
 */
enum class GameSound(val file: String) {
    MISSION_SOLVED("files/sounds/mission_solved.m4a"),
    LAST_MINUTE("files/sounds/last_minute.m4a"),
    VICTORY("files/sounds/victory.m4a"),
    DEFEAT("files/sounds/defeat.m4a"),
    AMBIENCE_MYSTERY("files/sounds/ambience_mystery.wav"),
    AMBIENCE_TENSION("files/sounds/ambience_tension.wav"),
    AMBIENCE_CLOCKWORK("files/sounds/ambience_clockwork.wav"),
    INTRO_GONG("files/sounds/intro_gong.m4a"),
    INTRO_SUSPENSE("files/sounds/intro_suspense.m4a"),
    INTRO_BELLS("files/sounds/intro_bells.m4a"),
}

/** The loop of an ambience. */
val GameAmbience.sound: GameSound
    get() = when (this) {
        GameAmbience.MYSTERY -> GameSound.AMBIENCE_MYSTERY
        GameAmbience.TENSION -> GameSound.AMBIENCE_TENSION
        GameAmbience.CLOCKWORK -> GameSound.AMBIENCE_CLOCKWORK
    }

/** The sound of an intro. */
val IntroSound.sound: GameSound
    get() = when (this) {
        IntroSound.GONG -> GameSound.INTRO_GONG
        IntroSound.SUSPENSE -> GameSound.INTRO_SUSPENSE
        IntroSound.BELLS -> GameSound.INTRO_BELLS
    }

/**
 * Plays the sounds of a game on the phone of a player: once over what plays, or one in a loop at a
 * time. A silenced phone keeps quiet, and so does an app in the background.
 */
interface SoundPlayer {

    /** Plays [sound] once. */
    fun play(sound: GameSound)

    /** Plays [sound] in a loop until stopped, in the place of the loop before, if another. */
    fun loop(sound: GameSound)

    /** Stops the loop, if one plays. */
    fun stopLoop()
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
