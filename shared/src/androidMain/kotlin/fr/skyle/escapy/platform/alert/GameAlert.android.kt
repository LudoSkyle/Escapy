package fr.skyle.escapy.platform.alert

import android.content.Context
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import co.touchlab.kermit.Logger

/**
 * The notification sound, played as a notification: the ringer mode decides, so a silenced phone
 * stays silent. A hint adds two short pulses, which need the VIBRATE permission.
 */
internal class AndroidGameAlert(private val context: Context) : GameAlert {

    override fun hintReceived() {
        Logger.i { "A hint arrived: sound and vibration" }
        playNotificationSound()
        vibrator()?.vibrate(VibrationEffect.createWaveform(PULSES, NO_REPEAT))
    }

    override fun messageReceived() {
        playNotificationSound()
    }

    private fun playNotificationSound() {
        try {
            val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(context, sound)?.play()
        } catch (exception: RuntimeException) {
            Logger.w(throwable = exception) { "Failed to play the notification sound" }
        }
    }

    private fun vibrator(): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }

    private companion object {
        // Off, on, off, on, in milliseconds
        val PULSES = longArrayOf(0, 180, 120, 180)
        const val NO_REPEAT = -1
    }
}
