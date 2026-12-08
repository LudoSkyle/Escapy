package fr.skyle.escapy.ui.core.game

import androidx.compose.runtime.Composable
import fr.skyle.escapy.ui.core.event.ObserveEvents
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Calls [leave] when the game [gameId] ends while the screen is there: a screen opened over the game
 * screen goes back to it, where the end is revealed. Back from the background, the screen still
 * leaves for an end that came meanwhile.
 */
@Composable
fun LeaveWhenGameEnds(
    gameId: String,
    leave: () -> Unit,
) {
    // Its own key: the screen keeps its view model under the id of the game
    val viewModel: GameEndViewModel = koinViewModel(key = "$gameId:end") { parametersOf(gameId) }
    ObserveEvents(viewModel.ended) {
        leave()
    }
}
