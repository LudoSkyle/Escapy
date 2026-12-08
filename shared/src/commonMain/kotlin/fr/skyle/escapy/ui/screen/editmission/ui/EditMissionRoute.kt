package fr.skyle.escapy.ui.screen.editmission.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.skyle.escapy.designsystem.core.snackbar.rememberESSnackbarState
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.qr_image_solves
import fr.skyle.escapy.resources.qr_image_unlocks
import fr.skyle.escapy.ui.core.error.gameErrorMessages
import fr.skyle.escapy.ui.core.event.ObserveEvents
import fr.skyle.escapy.ui.core.mission.MissionQrCodeRole
import fr.skyle.escapy.ui.core.mission.missionQrCodeFileName
import fr.skyle.escapy.ui.core.mission.missionQrCodeImage
import fr.skyle.escapy.ui.main.navigation.MissionTarget
import fr.skyle.escapy.ui.screen.editmission.ui.EditMissionViewModel.EditMissionEvent
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun EditMissionRoute(
    target: MissionTarget,
    missionId: String?,
    navigateBack: () -> Unit,
    viewModel: EditMissionViewModel = koinViewModel(key = "$target/$missionId") { parametersOf(target, missionId) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isDeleteDialogShown by rememberSaveable { mutableStateOf(false) }
    val snackbarState = rememberESSnackbarState()
    val errorMessages = gameErrorMessages()
    val textMeasurer = rememberTextMeasurer()
    val solvesText = stringResource(Res.string.qr_image_solves)
    val unlocksText = stringResource(Res.string.qr_image_unlocks)

    ObserveEvents(viewModel.event) { event ->
        when (event) {
            EditMissionEvent.Closed -> {
                // Closed first: a dialog is a window of its own, which would stay during the transition
                isDeleteDialogShown = false
                navigateBack()
            }
            EditMissionEvent.ActionFinished -> isDeleteDialogShown = false
            is EditMissionEvent.ShowError -> snackbarState.show(message = errorMessages.getValue(event.error))
        }
    }

    EditMissionScreen(
        uiState = uiState,
        isDeleteDialogShown = isDeleteDialogShown,
        snackbarState = snackbarState,
        onBackClicked = navigateBack,
        onTitleChanged = viewModel::onTitleChanged,
        onStatementChanged = viewModel::onStatementChanged,
        onTypeChanged = viewModel::onTypeChanged,
        onAnswerChanged = viewModel::onAnswerChanged,
        onAnswerAdded = viewModel::onAnswerAdded,
        onAnswerRemoved = viewModel::onAnswerRemoved,
        onTriggerChanged = viewModel::onTriggerChanged,
        onKeywordChanged = viewModel::onKeywordChanged,
        onKeywordAdded = viewModel::onKeywordAdded,
        onKeywordRemoved = viewModel::onKeywordRemoved,
        onFinalChanged = viewModel::onFinalChanged,
        onMaxAttemptsDecreased = viewModel::onMaxAttemptsDecreased,
        onMaxAttemptsIncreased = viewModel::onMaxAttemptsIncreased,
        onShareQrCodeClicked = { role ->
            val content = if (role == MissionQrCodeRole.SOLVE) uiState.solveQrCode else uiState.unlockQrCode
            if (content != null) {
                val roleText = if (role == MissionQrCodeRole.SOLVE) solvesText else unlocksText
                val title = uiState.title.trim()
                viewModel.onShareQrCodeClicked(
                    image = missionQrCodeImage(content = content, title = title, role = roleText, textMeasurer = textMeasurer),
                    fileName = missionQrCodeFileName(title = title, role = roleText),
                )
            }
        },
        onSaveClicked = viewModel::onSaveClicked,
        onDeleteClicked = { isDeleteDialogShown = true },
        onDeleteDismissed = { if (!uiState.isDeleting) isDeleteDialogShown = false },
        onDeleteConfirmed = viewModel::onDeleteConfirmed,
    )
}
