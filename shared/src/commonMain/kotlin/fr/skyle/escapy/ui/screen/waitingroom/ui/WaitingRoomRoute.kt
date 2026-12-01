package fr.skyle.escapy.ui.screen.waitingroom.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.skyle.escapy.designsystem.core.snackbar.rememberESSnackbarState
import fr.skyle.escapy.domain.model.GameState
import fr.skyle.escapy.domain.validation.JoinCodeQr
import fr.skyle.escapy.platform.screen.KeepScreenOn
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.share_game_message
import fr.skyle.escapy.ui.core.error.gameErrorMessages
import fr.skyle.escapy.ui.core.event.ObserveEvents
import fr.skyle.escapy.ui.screen.waitingroom.ui.WaitingRoomViewModel.WaitingRoomEvent
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun WaitingRoomRoute(
    gameId: String,
    navigateBack: () -> Unit,
    // Home, whatever led to the game (a scenario, for one): once it is over or gone
    navigateHome: () -> Unit,
    // At its launch, the game shows its intro full screen
    navigateToGame: (isLaunch: Boolean) -> Unit,
    // A mission to change, or null for a new one
    navigateToEditMission: (missionId: String?) -> Unit,
    viewModel: WaitingRoomViewModel = koinViewModel(key = gameId) { parametersOf(gameId) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var playerIdToKick by rememberSaveable { mutableStateOf<String?>(null) }
    var isLeaveDialogShown by rememberSaveable { mutableStateOf(false) }
    var isCancelDialogShown by rememberSaveable { mutableStateOf(false) }
    val snackbarState = rememberESSnackbarState()
    val errorMessages = gameErrorMessages()

    ObserveEvents(viewModel.event) { event ->
        when (event) {
            WaitingRoomEvent.Closed -> {
                // Closed first: a dialog is a window of its own, which would stay during the transition
                playerIdToKick = null
                isLeaveDialogShown = false
                isCancelDialogShown = false
                navigateHome()
            }
            is WaitingRoomEvent.Started -> {
                playerIdToKick = null
                isLeaveDialogShown = false
                isCancelDialogShown = false
                navigateToGame(event.isLaunch)
            }
            WaitingRoomEvent.ActionFinished -> {
                playerIdToKick = null
                isLeaveDialogShown = false
                isCancelDialogShown = false
            }
            is WaitingRoomEvent.ShowError -> snackbarState.show(message = errorMessages.getValue(event.error))
        }
    }

    // The phone stays awake while the players wait for the launch
    KeepScreenOn()

    // A player who left meanwhile is no longer to exclude: the dialog goes with them
    val playerToKick = (uiState.state as? GameState.Available)?.players?.firstOrNull { player ->
        player.userId == playerIdToKick
    }

    // The invitation to share: the title of the game and its link
    val game = (uiState.state as? GameState.Available)?.game
    val shareMessage = game?.let { shared ->
        stringResource(Res.string.share_game_message, shared.title, JoinCodeQr.contentOf(joinCode = shared.joinCode))
    }

    WaitingRoomScreen(
        uiState = uiState,
        playerToKick = playerToKick,
        isLeaveDialogShown = isLeaveDialogShown,
        isCancelDialogShown = isCancelDialogShown,
        snackbarState = snackbarState,
        onBackClicked = navigateBack,
        onHomeClicked = navigateHome,
        onStartClicked = viewModel::onStartClicked,
        onAddMissionClicked = { navigateToEditMission(null) },
        onMissionClicked = { missionId -> navigateToEditMission(missionId) },
        onKickClicked = { player -> playerIdToKick = player.userId },
        onKickDismissed = { if (!uiState.isKicking) playerIdToKick = null },
        onKickConfirmed = { playerToKick?.let { player -> viewModel.onKickConfirmed(playerId = player.userId) } },
        onLeaveClicked = { isLeaveDialogShown = true },
        onLeaveDismissed = { if (!uiState.isLeaving) isLeaveDialogShown = false },
        onLeaveConfirmed = viewModel::onLeaveConfirmed,
        onCancelClicked = { isCancelDialogShown = true },
        onCancelDismissed = { if (!uiState.isCancelling) isCancelDialogShown = false },
        onCancelConfirmed = viewModel::onCancelConfirmed,
        onShareLinkClicked = { shareMessage?.let { message -> viewModel.onShareLinkClicked(message = message) } },
    )
}
