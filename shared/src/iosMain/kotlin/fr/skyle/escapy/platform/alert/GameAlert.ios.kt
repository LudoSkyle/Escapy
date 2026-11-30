package fr.skyle.escapy.platform.alert

import co.touchlab.kermit.Logger
import platform.AudioToolbox.AudioServicesPlayAlertSound
import platform.AudioToolbox.AudioServicesPlaySystemSound

/**
 * The system's sounds. A hint plays the alert sound, which iOS plays with a vibration, and replaces
 * by the vibration alone when the phone is silenced; a message plays a system sound, silent then.
 */
internal class IosGameAlert : GameAlert {

    override fun hintReceived() {
        Logger.i { "A hint arrived: sound and vibration" }
        AudioServicesPlayAlertSound(HINT_SOUND)
    }

    override fun messageReceived() {
        AudioServicesPlaySystemSound(MESSAGE_SOUND)
    }

    private companion object {
        // The system sound of a received message, and the lighter one of a message in a conversation
        const val HINT_SOUND: UInt = 1007u
        const val MESSAGE_SOUND: UInt = 1003u
    }
}
