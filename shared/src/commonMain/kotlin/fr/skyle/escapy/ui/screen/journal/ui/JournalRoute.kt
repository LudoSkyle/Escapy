package fr.skyle.escapy.ui.screen.journal.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun JournalRoute(
    gameId: String,
    navigateBack: () -> Unit,
    viewModel: JournalViewModel = koinViewModel(key = gameId) { parametersOf(gameId) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    JournalScreen(
        uiState = uiState,
        onBackClicked = navigateBack,
    )
}
