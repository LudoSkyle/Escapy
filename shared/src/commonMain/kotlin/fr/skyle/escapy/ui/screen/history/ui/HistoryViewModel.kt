package fr.skyle.escapy.ui.screen.history.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.domain.model.GameSummary
import fr.skyle.escapy.domain.usecase.game.WatchMyGamesUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * The finished games of the user, kept a year (ADR-0008), the last ended first: a game that ended
 * before its history was kept has no end time, and comes last, in the order of the list.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val watchMyGamesUseCase: WatchMyGamesUseCase,
) : ViewModel() {

    // Raised by a retry, after a failed read: the games are observed again
    private val readAttempt = MutableStateFlow(0)

    val uiState: StateFlow<HistoryUIState> = readAttempt
        .flatMapLatest {
            watchMyGamesUseCase()
                .map<List<GameSummary>, HistoryUIState> { games ->
                    HistoryUIState.Loaded(
                        games = games
                            .filter { game -> game.status == GameStatus.FINISHED }
                            .sortedByDescending { game -> game.finishedAt },
                    )
                }
                .onStart { emit(HistoryUIState.Loading) }
                .catch { exception ->
                    Logger.e(throwable = exception) { "Failed to read the history" }
                    emit(HistoryUIState.Failed)
                }
        }
        .stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(), initialValue = HistoryUIState.Loading)

    fun onRetryClicked() {
        readAttempt.update { attempt -> attempt + 1 }
    }

    sealed interface HistoryUIState {
        data object Loading : HistoryUIState
        data class Loaded(val games: List<GameSummary>) : HistoryUIState
        data object Failed : HistoryUIState
    }
}
