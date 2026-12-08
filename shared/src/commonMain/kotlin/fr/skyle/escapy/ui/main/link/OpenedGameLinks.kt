package fr.skyle.escapy.ui.main.link

import fr.skyle.escapy.domain.validation.JoinCodeQr
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.mp.KoinPlatform

/**
 * The code of the last link of a game that opened the app, until the home screen joins its game: at
 * once for a signed-in user, after the sign-in otherwise. A newer link replaces one not joined yet.
 */
class OpenedGameLinks {

    private val _joinCode = MutableStateFlow<String?>(null)
    val joinCode: StateFlow<String?> = _joinCode.asStateFlow()

    /** Keeps the code of [url], if it is the link of a game. Returns whether it is. */
    fun open(url: String): Boolean {
        val code = JoinCodeQr.joinCodeOf(content = url) ?: return false
        _joinCode.value = code
        return true
    }

    /** The game of [code] is being joined: the link is done with, unless a newer one came. */
    fun consume(code: String) {
        _joinCode.compareAndSet(expect = code, update = null)
    }
}

/**
 * Hands a link that opened the app to it, from the code of each platform (Android, iOS). Returns
 * whether it is the link of a game; another link is left to whatever else reads it.
 */
fun openGameLink(url: String): Boolean = KoinPlatform.getKoin().get<OpenedGameLinks>().open(url = url)
