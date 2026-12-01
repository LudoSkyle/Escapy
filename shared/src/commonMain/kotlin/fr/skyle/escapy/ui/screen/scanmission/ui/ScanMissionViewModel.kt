package fr.skyle.escapy.ui.screen.scanmission.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import fr.skyle.escapy.domain.model.QrScan
import fr.skyle.escapy.domain.model.QrScanResult
import fr.skyle.escapy.domain.usecase.mission.ScanMissionQrCodeUseCase
import fr.skyle.escapy.domain.validation.JoinCodeQr
import fr.skyle.escapy.domain.validation.MissionQrCode
import fr.skyle.escapy.ui.core.error.GameError
import fr.skyle.escapy.ui.core.error.toGameError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/**
 * The QR code of a mission read by the camera, in a game, then sent to the server, which solves or
 * unlocks the mission it belongs to. The camera reads the same code many times a second: reading
 * pauses while a code is sent, and a content refused is let be. A content that can never do anything
 * (not a code of Escapy, the code of a game, a code already used) is let be while the screen is open;
 * an unknown one only a while: the code of a mission still locked works once it unlocks.
 */
class ScanMissionViewModel(
    private val gameId: String,
    private val scanMissionQrCodeUseCase: ScanMissionQrCodeUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScanMissionUIState())
    val uiState: StateFlow<ScanMissionUIState> = _uiState.asStateFlow()

    private val _event = Channel<ScanMissionEvent>(Channel.BUFFERED)
    val event = _event.receiveAsFlow()

    // Contents refused for good, ignored until the screen closes
    private val refusedContents = mutableSetOf<String>()

    // The content that failed last for a reason that may pass, ignored for a while
    private var failedContent: String? = null
    private var failureExpiry: Job? = null

    fun onCameraUnavailable() {
        _uiState.update { uiState ->
            uiState.copy(isCameraUnavailable = true)
        }
    }

    fun onQrCodeRead(content: String) {
        val uiState = _uiState.value
        if (uiState.isSending || uiState.scan != null || content in refusedContents || content == failedContent) return

        if (!MissionQrCode.isMissionQrCode(content = content)) {
            val error = if (JoinCodeQr.joinCodeOf(content = content) != null) GameError.GAME_QR_CODE_IN_GAME else GameError.NOT_A_MISSION_QR_CODE
            refuse(content = content, error = error, isForGood = true)
            return
        }

        // Before anything else, the next readings of the same code come at once
        _uiState.update { state ->
            state.copy(isSending = true)
        }
        viewModelScope.launch {
            try {
                val scan = scanMissionQrCodeUseCase(gameId = gameId, content = content)

                when (scan.result) {
                    QrScanResult.SOLVED, QrScanResult.UNLOCKED -> {
                        refusedContents += content
                        _uiState.update { state ->
                            state.copy(isSending = false, scan = scan)
                        }
                        _event.send(ScanMissionEvent.MissionChanged)
                    }

                    QrScanResult.ALREADY_SOLVED, QrScanResult.ALREADY_UNLOCKED -> {
                        refusedContents += content
                        _uiState.update { state ->
                            state.copy(isSending = false)
                        }
                        _event.send(ScanMissionEvent.ShowAlreadyUsed(scan = scan))
                    }
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { "Failed to scan the QR code of a mission" }

                _uiState.update { state ->
                    state.copy(isSending = false)
                }
                refuse(content = content, error = exception.toGameError(), isForGood = false)
            }
        }
    }

    /** Back to the camera, after a code that did something, for the next one. */
    fun onScanAnotherClicked() {
        _uiState.update { uiState ->
            uiState.copy(scan = null)
        }
    }

    private fun refuse(content: String, error: GameError, isForGood: Boolean) {
        if (isForGood) {
            refusedContents += content
        } else {
            failedContent = content
            failureExpiry?.cancel()
            failureExpiry = viewModelScope.launch {
                delay(FAILURE_DURATION)
                failedContent = null
            }
        }
        viewModelScope.launch {
            _event.send(ScanMissionEvent.ShowError(error = error))
        }
    }

    data class ScanMissionUIState(
        // True while a code read is being sent
        val isSending: Boolean = false,
        val isCameraUnavailable: Boolean = false,
        // What the last code did, shown over the camera until the player goes on
        val scan: QrScan? = null,
    ) {
        val isReading: Boolean
            get() = !isSending && scan == null
    }

    sealed interface ScanMissionEvent {
        // A mission was just solved or unlocked: the phone tells it
        data object MissionChanged : ScanMissionEvent
        data class ShowAlreadyUsed(val scan: QrScan) : ScanMissionEvent
        data class ShowError(val error: GameError) : ScanMissionEvent
    }

    private companion object {
        val FAILURE_DURATION = 5.seconds
    }
}
