package fr.skyle.escapy.ui.screen.journal.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import fr.skyle.escapy.domain.model.JournalEntry
import fr.skyle.escapy.domain.usecase.journal.WatchJournalUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * The journal of a game, for its game master: the answers the players sent, right or wrong, and
 * the missions unlocked or validated, the newest first.
 */
class JournalViewModel(
    gameId: String,
    watchJournalUseCase: WatchJournalUseCase,
) : ViewModel() {

    val uiState: StateFlow<JournalUIState> = watchJournalUseCase(gameId = gameId)
        .map { entries -> JournalUIState(entries = entries) }
        .catch { exception ->
            Logger.e(throwable = exception) { "Failed to read the journal" }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = JournalUIState(),
        )

    data class JournalUIState(
        // Null until read
        val entries: List<JournalEntry>? = null,
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
