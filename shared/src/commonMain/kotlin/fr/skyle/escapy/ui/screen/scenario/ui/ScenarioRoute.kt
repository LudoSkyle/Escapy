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
import fr.skyle.escapy.resources.error_camera_denied
import fr.skyle.escapy.resources.error_image_unreadable
import fr.skyle.escapy.platform.image.ImagePickerFailure
import fr.skyle.escapy.platform.image.rememberImagePicker
import androidx.compose.runtime.remember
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
    // The hint being written stays when its dialog closes on a failure, to be sent again
    var isHintDialogShown by rememberSaveable { mutableStateOf(false) }
    var hintDraft by rememberSaveable { mutableStateOf("") }
    var hintIdToRemove by rememberSaveable { mutableStateOf<String?>(null) }
    var hintIdToView by rememberSaveable { mutableStateOf<String?>(null) }
    var isCharacterAvatarSheetShown by rememberSaveable { mutableStateOf(false) }
    var hintImageFailure by remember { mutableStateOf<ImagePickerFailure?>(null) }
    val imagePicker = rememberImagePicker(
        onImagePicked = { jpeg ->
            hintImageFailure = null
            viewModel.onHintImagePicked(jpeg = jpeg)
        },
        onFailed = { failure -> hintImageFailure = failure },
    )
    val snackbarState = rememberESSnackbarState()
    val errorMessages = gameErrorMessages()
    val savedMessage = stringResource(Res.string.scenario_saved)

    ObserveEvents(viewModel.event) { event ->
        when (event) {
            is ScenarioEvent.Created -> navigateToCreatedScenario(event.scenarioId)
            ScenarioEvent.Saved -> snackbarState.show(message = savedMessage)
            ScenarioEvent.HintAdded -> {
                hintDraft = ""
                isHintDialogShown = false
            }
            ScenarioEvent.Closed -> {
                // Closed first: a dialog is a window of its own, which would stay during the transition
                isDeleteDialogShown = false
                navigateBack()
            }
            ScenarioEvent.ActionFinished -> {
                isDeleteDialogShown = false
                isHintDialogShown = false
                hintIdToRemove = null
            }
            is ScenarioEvent.ShowError -> snackbarState.show(message = errorMessages.getValue(event.error))
        }
    }

    ScenarioScreen(
        uiState = uiState,
        isDeleteDialogShown = isDeleteDialogShown,
        hintDraft = if (isHintDialogShown) hintDraft else null,
        hintIdToRemove = hintIdToRemove,
        isCharacterAvatarSheetShown = isCharacterAvatarSheetShown,
        hintImageToView = hintIdToView?.let { hintId -> uiState.hintImages[hintId] },
        canTakePhoto = imagePicker.canTakePhoto,
        hintImageError = when (hintImageFailure) {
            ImagePickerFailure.UNREADABLE -> stringResource(Res.string.error_image_unreadable)
            ImagePickerFailure.CAMERA_DENIED -> stringResource(Res.string.error_camera_denied)
            null -> null
        },
        snackbarState = snackbarState,
        onBackClicked = navigateBack,
        onTitleChanged = viewModel::onTitleChanged,
        onIntroChanged = viewModel::onIntroChanged,
        onEpilogueWonChanged = viewModel::onEpilogueWonChanged,
        onEpilogueLostChanged = viewModel::onEpilogueLostChanged,
        onCharacterNameChanged = viewModel::onCharacterNameChanged,
        onCharacterAvatarClicked = { isCharacterAvatarSheetShown = true },
        onCharacterAvatarChosen = { avatarId ->
            viewModel.onCharacterAvatarChosen(avatarId = avatarId)
            isCharacterAvatarSheetShown = false
        },
        onCharacterAvatarDismissed = { isCharacterAvatarSheetShown = false },
        onDurationDecreased = viewModel::onDurationDecreased,
        onDurationIncreased = viewModel::onDurationIncreased,
        onHintLimitDecreased = viewModel::onHintLimitDecreased,
        onHintLimitIncreased = viewModel::onHintLimitIncreased,
        onIntroSoundChosen = viewModel::onIntroSoundChosen,
        onSaveClicked = viewModel::onSaveClicked,
        onMissionClicked = { missionId -> navigateToEditMission(missionId) },
        onAddMissionClicked = { navigateToEditMission(null) },
        onCreateGameClicked = navigateToCreateGame,
        onDeleteClicked = { isDeleteDialogShown = true },
        onExportClicked = viewModel::onExportClicked,
        onDeleteDismissed = { if (!uiState.isDeleting) isDeleteDialogShown = false },
        onDeleteConfirmed = viewModel::onDeleteConfirmed,
        onAddHintClicked = {
            hintDraft = ""
            hintImageFailure = null
            viewModel.onHintSheetOpened()
            isHintDialogShown = true
        },
        onHintDraftChanged = { text ->
            hintDraft = text
            viewModel.onHintDraftEdited()
        },
        onPickImageClicked = imagePicker::pickFromGallery,
        onTakePhotoClicked = imagePicker::takePhoto,
        onHintImageRemoved = viewModel::onHintImageRemoved,
        onAddHintDismissed = { if (!uiState.isAddingHint) isHintDialogShown = false },
        onAddHintConfirmed = { viewModel.onHintAddClicked(text = hintDraft) },
        onRemoveHintClicked = { hintId -> hintIdToRemove = hintId },
        onRemoveHintDismissed = { if (uiState.removingHintId == null) hintIdToRemove = null },
        onRemoveHintConfirmed = { hintIdToRemove?.let(viewModel::onHintRemoveConfirmed) },
        onHintImageClicked = { hintId -> hintIdToView = hintId },
        onHintImageRetried = viewModel::onHintImageRetried,
        onHintImageDismissed = { hintIdToView = null },
        onHintTriggerClicked = viewModel::onHintTriggerClicked,
        onHintMissionChosen = viewModel::onHintMissionChosen,
        onTriggerManualChosen = viewModel::onTriggerManualChosen,
        onTriggerAfterPlayChosen = viewModel::onTriggerAfterPlayChosen,
        onTriggerBeforeEndChosen = viewModel::onTriggerBeforeEndChosen,
        onTriggerMissionChosen = viewModel::onTriggerMissionChosen,
        onTriggerMinutesDecreased = viewModel::onTriggerMinutesDecreased,
        onTriggerMinutesIncreased = viewModel::onTriggerMinutesIncreased,
        onTriggerConditionChosen = viewModel::onTriggerConditionChosen,
        onTriggerConfirmed = viewModel::onTriggerConfirmed,
        onTriggerDismissed = viewModel::onTriggerDismissed,
    )
}
