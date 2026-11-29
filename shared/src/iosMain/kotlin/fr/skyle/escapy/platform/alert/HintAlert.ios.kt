package fr.skyle.escapy.platform.alert

import co.touchlab.kermit.Logger
import platform.AudioToolbox.AudioServicesPlayAlertSound

/**
 * The system's alert sound, which iOS plays with a vibration, and replaces by the vibration alone
 * when the phone is silenced.
 */
internal class IosHintAlert : HintAlert {

    override fun alert() {
        Logger.i { "A hint arrived: sound and vibration" }
        AudioServicesPlayAlertSound(ALERT_SOUND)
    }

    private companion object {
        // The system sound of a received message
        const val ALERT_SOUND: UInt = 1007u
    }
}
