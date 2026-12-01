package fr.skyle.escapy.fake

import fr.skyle.escapy.platform.sound.GameSound
import fr.skyle.escapy.platform.sound.SoundPlayer

/** Records the sounds played, and the loop playing, instead of playing them. */
class FakeSoundPlayer : SoundPlayer {

    val played = mutableListOf<GameSound>()
    var loop: GameSound? = null

    override fun play(sound: GameSound) {
        played += sound
    }

    override fun loop(sound: GameSound) {
        loop = sound
    }

    override fun stopLoop() {
        loop = null
    }
}
