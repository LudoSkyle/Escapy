package fr.skyle.escapy.fake

import fr.skyle.escapy.platform.sound.GameSound
import fr.skyle.escapy.platform.sound.SoundPlayer

/** Records the sounds played instead of playing them. */
class FakeSoundPlayer : SoundPlayer {

    val played = mutableListOf<GameSound>()

    override fun play(sound: GameSound) {
        played += sound
    }
}
