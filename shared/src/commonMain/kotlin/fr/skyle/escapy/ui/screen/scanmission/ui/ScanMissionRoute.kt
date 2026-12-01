package fr.skyle.escapy.ui.screen.scanmission.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.skyle.escapy.designsystem.core.snackbar.rememberESSnackbarState
import fr.skyle.escapy.domain.model.QrScanResult
import fr.skyle.escapy.platform.camera.CameraPermissionStatus
import fr.skyle.escapy.platform.camera.QrCodeCamera
import fr.skyle.escapy.platform.camera.rememberCameraPermissionState
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.scan_mission_already_solved
import fr.skyle.escapy.resources.scan_mission_already_unlocked
import fr.skyle.escapy.ui.core.error.gameErrorMessages
import fr.skyle.escapy.ui.core.event.ObserveEvents
import fr.skyle.escapy.ui.core.scan.QrScanScreen
import fr.skyle.escapy.ui.screen.scanmission.ui.ScanMissionViewModel.ScanMissionEvent
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ScanMissionRoute(
    gameId: String,
    navigateBack: () -> Unit,
    viewModel: ScanMissionViewModel = koinViewModel(key = gameId) { parametersOf(gameId) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val cameraPermission = rememberCameraPermissionState()
    val snackbarState = rememberESSnackbarState()
    val errorMessages = gameErrorMessages()
    val hapticFeedback = LocalHapticFeedback.current

    // The user opened the scan to use the camera: asked at once, the first time
    LaunchedEffect(Unit) {
        if (cameraPermission.status == CameraPermissionStatus.UNKNOWN) {
            cameraPermission.request()
        }
    }

    ObserveEvents(viewModel.event) { event ->
        when (event) {
            ScanMissionEvent.MissionChanged -> hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
            is ScanMissionEvent.ShowAlreadyUsed -> snackbarState.show(
                message = getString(
                    if (event.scan.result == QrScanResult.ALREADY_SOLVED) Res.string.scan_mission_already_solved else Res.string.scan_mission_already_unlocked,
                    event.scan.missionTitle,
                ),
            )
            is ScanMissionEvent.ShowError -> snackbarState.show(message = errorMessages.getValue(event.error))
        }
    }

    QrScanScreen(
        texts = missionQrScanTexts(),
        isBusy = uiState.isSending,
        isCameraUnavailable = uiState.isCameraUnavailable,
        cameraPermissionStatus = cameraPermission.status,
        snackbarState = snackbarState,
        onBackClicked = navigateBack,
        onAllowCameraClicked = cameraPermission::request,
        onOpenSettingsClicked = cameraPermission::openAppSettings,
        camera = { modifier ->
            QrCodeCamera(
                modifier = modifier,
                isReading = uiState.isReading,
                onQrCodeRead = viewModel::onQrCodeRead,
                onCameraUnavailable = viewModel::onCameraUnavailable,
            )
        },
        overlay = uiState.scan?.let { scan ->
            {
                ScanResultPanel(
                    scan = scan,
                    onBackToGameClicked = navigateBack,
                    onScanAnotherClicked = viewModel::onScanAnotherClicked,
                )
            }
        },
    )
}
