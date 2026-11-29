package fr.skyle.escapy.ui.screen.scenarios.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ScenariosRoute(
    navigateBack: () -> Unit,
    // A scenario to change, or null for a new one
    navigateToScenario: (scenarioId: String?) -> Unit,
    viewModel: ScenariosViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ScenariosScreen(
        uiState = uiState,
        onBackClicked = navigateBack,
        onScenarioClicked = { scenarioId -> navigateToScenario(scenarioId) },
        onNewScenarioClicked = { navigateToScenario(null) },
    )
}
