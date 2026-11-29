package fr.skyle.escapy.ui.screen.scenario.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.skyle.escapy.designsystem.core.snackbar.rememberESSnackbarState
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.scenario_saved
import fr.skyle.escapy.ui.core.error.gameErrorMessages
import fr.skyle.escapy.ui.core.event.ObserveEvents
import fr.skyle.escapy.ui.screen.scenario.ui.ScenarioViewModel.ScenarioEvent
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ScenarioRoute(
    scenarioId: String?,
    navigateBack: () -> Unit,
    // The new scenario, opened again by its id, with its missions
    navigateToCreatedScenario: (scenarioId: String) -> Unit,
    // A mission to change, or null for a new one
    navigateToEditMission: (missionId: String?) -> Unit,
    navigateToCreateGame: () -> Unit,
    viewModel: ScenarioViewModel = koinViewModel(key = "scenario/$scenarioId") { parametersOf(scenarioId) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isDeleteDialogShown by rememberSaveable { mutableStateOf(false) }
    val snackbarState = rememberESSnackbarState()
    val errorMessages = gameErrorMessages()
    val savedMessage = stringResource(Res.string.scenario_saved)

    ObserveEvents(viewModel.event) { event ->
        when (event) {
            is ScenarioEvent.Created -> navigateToCreatedScenario(event.scenarioId)
            ScenarioEvent.Saved -> snackbarState.show(message = savedMessage)
            ScenarioEvent.Closed -> {
                // Closed first: a dialog is a window of its own, which would stay during the transition
                isDeleteDialogShown = false
                navigateBack()
            }
            ScenarioEvent.ActionFinished -> isDeleteDialogShown = false
            is ScenarioEvent.ShowError -> snackbarState.show(message = errorMessages.getValue(event.error))
        }
    }

    ScenarioScreen(
        uiState = uiState,
        isDeleteDialogShown = isDeleteDialogShown,
        snackbarState = snackbarState,
        onBackClicked = navigateBack,
        onTitleChanged = viewModel::onTitleChanged,
        onIntroChanged = viewModel::onIntroChanged,
        onDurationDecreased = viewModel::onDurationDecreased,
        onDurationIncreased = viewModel::onDurationIncreased,
        onSaveClicked = viewModel::onSaveClicked,
        onMissionClicked = { missionId -> navigateToEditMission(missionId) },
        onAddMissionClicked = { navigateToEditMission(null) },
        onCreateGameClicked = navigateToCreateGame,
        onDeleteClicked = { isDeleteDialogShown = true },
        onDeleteDismissed = { if (!uiState.isDeleting) isDeleteDialogShown = false },
        onDeleteConfirmed = viewModel::onDeleteConfirmed,
    )
}
