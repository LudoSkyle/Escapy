package fr.skyle.escapy.platform.sound

import android.app.Activity
import android.app.Application
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Bundle
import co.touchlab.kermit.Logger
import fr.skyle.escapy.resources.Res
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The sounds through MediaPlayer, on the stream of a game. Each file is copied once into the cache,
 * where MediaPlayer reads it. The ringer mode decides, as for the alert of a hint: a silenced phone
 * stays silent. The loop pauses while no screen of the app is started (the app in the background) and
 * goes on when one starts again.
 */
internal class AndroidSoundPlayer(private val context: Context) : SoundPlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val players = mutableSetOf<MediaPlayer>()
    private var loopPlayer: MediaPlayer? = null
    private var startedActivities = 0

    init {
        (context.applicationContext as? Application)?.registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityStarted(activity: Activity) {
                    startedActivities += 1
                    if (startedActivities == 1) {
                        loopPlayer?.takeIf { !it.isPlaying }?.let { player ->
                            Logger.i { "Resuming the loop" }
                            player.start()
                        }
                    }
                }

                override fun onActivityStopped(activity: Activity) {
                    startedActivities = (startedActivities - 1).coerceAtLeast(0)
                    if (startedActivities == 0) {
                        loopPlayer?.takeIf { it.isPlaying }?.let { player ->
                            Logger.i { "Pausing the loop" }
                            player.pause()
                        }
                    }
                }

                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
                override fun onActivityResumed(activity: Activity) = Unit
                override fun onActivityPaused(activity: Activity) = Unit
                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
                override fun onActivityDestroyed(activity: Activity) = Unit
            },
        )
    }

    override fun play(sound: GameSound) {
        if (isSilenced()) return
        scope.launch {
            val player = newPlayer(sound) ?: return@launch
            players += player
            player.setOnCompletionListener { done ->
                players -= done
                done.release()
            }
            Logger.i { "Playing the sound ${sound.name}" }
            player.start()
        }
    }

    override fun loop(sound: GameSound) {
        stopLoop()
        if (isSilenced()) return
        scope.launch {
            val player = newPlayer(sound) ?: return@launch
            player.isLooping = true
            loopPlayer?.release()
            loopPlayer = player
            Logger.i { "Looping the sound ${sound.name}" }
            if (startedActivities > 0) player.start()
        }
    }

    override fun stopLoop() {
        loopPlayer?.let { player ->
            Logger.i { "Stopping the loop" }
            player.stop()
            player.release()
        }
        loopPlayer = null
    }

    private fun isSilenced(): Boolean =
        context.getSystemService(AudioManager::class.java)?.ringerMode != AudioManager.RINGER_MODE_NORMAL

    private suspend fun newPlayer(sound: GameSound): MediaPlayer? =
        try {
            val file = cachedFile(sound)
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                setDataSource(file.absolutePath)
                prepare()
            }
        } catch (exception: Exception) {
            Logger.w(throwable = exception) { "Failed to play the sound ${sound.name}" }
            null
        }

    // Read from the resources once per run of the app, then from the cache
    private suspend fun cachedFile(sound: GameSound): File = withContext(Dispatchers.IO) {
        val file = File(context.cacheDir, "sounds/${sound.file.substringAfterLast('/')}")
        if (!file.exists()) {
            file.parentFile?.mkdirs()
            file.writeBytes(Res.readBytes(sound.file))
        }
        file
    }
}
