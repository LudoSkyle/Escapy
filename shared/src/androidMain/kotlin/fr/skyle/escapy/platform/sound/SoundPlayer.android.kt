package fr.skyle.escapy.platform.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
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
 * stays silent.
 */
internal class AndroidSoundPlayer(private val context: Context) : SoundPlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val players = mutableSetOf<MediaPlayer>()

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
