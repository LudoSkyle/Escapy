package fr.skyle.escapy.ui.screen.history.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HistoryRoute(
    navigateBack: () -> Unit,
    navigateToGame: (gameId: String) -> Unit,
    viewModel: HistoryViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HistoryScreen(
        uiState = uiState,
        onBackClicked = navigateBack,
        onGameClicked = navigateToGame,
        onRetryClicked = viewModel::onRetryClicked,
    )
}
