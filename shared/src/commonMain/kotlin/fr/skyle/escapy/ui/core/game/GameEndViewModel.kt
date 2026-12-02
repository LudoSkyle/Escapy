package fr.skyle.escapy.ui.core.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import fr.skyle.escapy.domain.model.GameState
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.domain.usecase.game.WatchGameUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * Tells once that a game ended while a screen opened over its game screen was there (the chat, the
 * journal, the scan, a mission being written), so that the member goes back to see the end. Not when
 * the screen opens on a game already over: its chat and its journal stay open to read.
 */
class GameEndViewModel(
    gameId: String,
    watchGameUseCase: WatchGameUseCase,
) : ViewModel() {

    private val _ended = Channel<Unit>(Channel.CONFLATED)
    val ended = _ended.receiveAsFlow()

    init {
        viewModelScope.launch {
            var previous: GameStatus? = null
            watchGameUseCase(gameId = gameId)
                .catch { exception ->
                    Logger.e(throwable = exception) { "Failed to read the game" }
                }
                .collect { state ->
                    val status = (state as? GameState.Available)?.game?.status ?: return@collect
                    if (previous != null && previous != GameStatus.FINISHED && status == GameStatus.FINISHED) {
                        _ended.send(Unit)
                    }
                    previous = status
                }
        }
    }
}
