package fr.skyle.escapy.ui.screen.scenarios.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.skyle.escapy.designsystem.core.snackbar.rememberESSnackbarState
import fr.skyle.escapy.platform.archive.rememberArchivePicker
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.scenario_imported
import fr.skyle.escapy.resources.scenario_imported_without_images
import fr.skyle.escapy.ui.core.error.gameErrorMessages
import fr.skyle.escapy.ui.core.event.ObserveEvents
import fr.skyle.escapy.ui.screen.scenarios.ui.ScenariosViewModel.ScenariosEvent
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ScenariosRoute(
    navigateBack: () -> Unit,
    // A scenario to change, or null for a new one
    navigateToScenario: (scenarioId: String?) -> Unit,
    navigateToPremium: () -> Unit,
    viewModel: ScenariosViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarState = rememberESSnackbarState()
    val errorMessages = gameErrorMessages()
    val importedMessage = stringResource(Res.string.scenario_imported)
    val importedWithoutImagesMessage = stringResource(Res.string.scenario_imported_without_images)
    val archivePicker = rememberArchivePicker(
        onPicked = viewModel::onArchivePicked,
        onFailed = viewModel::onArchiveUnreadable,
    )

    ObserveEvents(viewModel.event) { event ->
        when (event) {
            is ScenariosEvent.Imported -> {
                navigateToScenario(event.scenarioId)
                snackbarState.show(message = if (event.hasDroppedImages) importedWithoutImagesMessage else importedMessage)
            }
            is ScenariosEvent.ShowError -> snackbarState.show(message = errorMessages.getValue(event.error))
            ScenariosEvent.OpenNewScenario -> navigateToScenario(null)
            ScenariosEvent.PickArchive -> archivePicker.pick()
            ScenariosEvent.OpenPremium -> navigateToPremium()
        }
    }

    ScenariosScreen(
        uiState = uiState,
        snackbarState = snackbarState,
        onImportClicked = viewModel::onImportClicked,
        onBackClicked = navigateBack,
        onScenarioClicked = { scenarioId -> navigateToScenario(scenarioId) },
        onNewScenarioClicked = viewModel::onNewScenarioClicked,
        onPremiumClicked = navigateToPremium,
    )
}
