package fr.skyle.escapy.platform.sound

import co.touchlab.kermit.Logger
import fr.skyle.escapy.resources.Res
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.AVFAudio.setActive
import platform.Foundation.NSData
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.create
import platform.UIKit.UIApplicationWillEnterForegroundNotification

/**
 * The sounds through AVAudioPlayer, in the ambient category of the audio session: it mixes with the
 * music of the phone, keeps quiet when the phone is silenced, and stops in the background; the loop
 * goes on when the app comes back. Each player is kept while it plays: a player released early stops
 * at once.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class IosSoundPlayer : SoundPlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val players = mutableListOf<AVAudioPlayer>()
    private var loopPlayer: AVAudioPlayer? = null
    private val data = mutableMapOf<GameSound, NSData>()
    private var isSessionReady = false

    init {
        NSNotificationCenter.defaultCenter.addObserverForName(
            name = UIApplicationWillEnterForegroundNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue,
        ) { _ ->
            loopPlayer?.takeIf { !it.playing }?.let { player ->
                Logger.i { "Resuming the loop" }
                player.play()
            }
        }
    }

    override fun play(sound: GameSound) {
        scope.launch {
            val player = newPlayer(sound) ?: return@launch
            // The players done playing go, the one starting stays
            players.removeAll { !it.playing }
            players += player
            Logger.i { "Playing the sound ${sound.name}" }
            player.play()
        }
    }

    override fun loop(sound: GameSound) {
        stopLoop()
        scope.launch {
            val player = newPlayer(sound) ?: return@launch
            player.numberOfLoops = -1
            loopPlayer?.stop()
            loopPlayer = player
            Logger.i { "Looping the sound ${sound.name}" }
            player.play()
        }
    }

    override fun stopLoop() {
        loopPlayer?.let { player ->
            Logger.i { "Stopping the loop" }
            player.stop()
        }
        loopPlayer = null
    }

    private suspend fun newPlayer(sound: GameSound): AVAudioPlayer? {
        readySession()
        val bytes = data[sound] ?: Res.readBytes(sound.file).toNSData().also { data[sound] = it }
        val player = AVAudioPlayer(data = bytes, error = null)
        if (!player.prepareToPlay()) {
            Logger.w { "Failed to prepare the sound ${sound.name}" }
            return null
        }
        return player
    }

    private fun readySession() {
        if (isSessionReady) return
        val session = AVAudioSession.sharedInstance()
        session.setCategory(AVAudioSessionCategoryAmbient, error = null)
        session.setActive(true, error = null)
        isSessionReady = true
    }

    private fun ByteArray.toNSData(): NSData =
        usePinned { pinned -> NSData.create(bytes = pinned.addressOf(0), length = size.toULong()) }
}
