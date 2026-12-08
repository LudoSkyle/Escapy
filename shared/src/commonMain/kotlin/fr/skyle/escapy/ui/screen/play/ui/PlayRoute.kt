package fr.skyle.escapy.ui.screen.play.ui

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.skyle.escapy.designsystem.core.snackbar.rememberESSnackbarState
import fr.skyle.escapy.domain.model.GameState
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.domain.model.QrScanResult
import fr.skyle.escapy.platform.image.ImagePickerFailure
import fr.skyle.escapy.platform.image.rememberImagePicker
import fr.skyle.escapy.platform.screen.KeepScreenOn
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_see_hint
import fr.skyle.escapy.resources.error_camera_denied
import fr.skyle.escapy.resources.error_image_unreadable
import fr.skyle.escapy.resources.hint_received
import fr.skyle.escapy.resources.mission_answer_right
import fr.skyle.escapy.resources.mission_solved_notice
import fr.skyle.escapy.resources.mission_unlocked_notice
import fr.skyle.escapy.ui.core.error.gameErrorMessages
import fr.skyle.escapy.ui.core.event.ObserveEvents
import fr.skyle.escapy.ui.core.mission.WrongAnswer
import fr.skyle.escapy.ui.screen.play.ui.PlayViewModel.PlayEvent
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The minutes the add-time dialog offers first. */
private const val DEFAULT_MINUTES_TO_ADD = 5

@Composable
fun PlayRoute(
    gameId: String,
    // Opened as the game starts: its intro shows full screen
    isLaunch: Boolean,
    navigateBack: () -> Unit,
    // Home, whatever led to the game (a scenario, for one): once it is over or gone
    navigateHome: () -> Unit,
    navigateToChat: () -> Unit,
    navigateToJournal: () -> Unit,
    navigateToScan: () -> Unit,
    // A mission to change, or null for a new one
    navigateToEditMission: (missionId: String?) -> Unit,
    viewModel: PlayViewModel = koinViewModel(key = gameId) { parametersOf(gameId) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var playerIdToKick by rememberSaveable { mutableStateOf<String?>(null) }
    var minutesToAdd by rememberSaveable { mutableStateOf<Int?>(null) }
    var isEndDialogShown by rememberSaveable { mutableStateOf(false) }
    // How the game master ends the game, once chosen in its dialog: true for a victory
    var isEndWon by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var isLeaveDialogShown by rememberSaveable { mutableStateOf(false) }
    var isDeleteDialogShown by rememberSaveable { mutableStateOf(false) }
    var missionIdToValidate by rememberSaveable { mutableStateOf<String?>(null) }
    // The sheet of a hint opens empty, whatever the last one held: its text, its image, its error
    var isHintDialogShown by rememberSaveable { mutableStateOf(false) }
    var hintDraft by rememberSaveable { mutableStateOf("") }
    var hintIdToDelete by rememberSaveable { mutableStateOf<String?>(null) }
    var hintIdToCancelTrigger by rememberSaveable { mutableStateOf<String?>(null) }
    var hintImageFailure by remember { mutableStateOf<ImagePickerFailure?>(null) }
    var hintIdToView by rememberSaveable { mutableStateOf<String?>(null) }
    // Shown once at the launch, kept closed through a rotation or a return from the chat
    var isIntroShown by rememberSaveable { mutableStateOf(isLaunch) }
    // At the launch, the count of three seconds then the intro, which the ViewModel runs once
    LaunchedEffect(Unit) {
        if (isLaunch) viewModel.onLaunched()
    }
    // Each second of the count of the launch, and each of the last ten seconds of the game, is felt
    // on the phone of a player
    val haptics = LocalHapticFeedback.current
    val playedGame = (uiState.state as? GameState.Available)?.game
    val isPlayer = playedGame?.isMaster == false
    LaunchedEffect(uiState.countdown) {
        if (uiState.countdown != null && isPlayer) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    val lastSecond = uiState.remaining?.inWholeSeconds?.takeIf { seconds ->
        playedGame?.status == GameStatus.RUNNING && seconds in 1..LAST_SECONDS_FELT
    }
    LaunchedEffect(lastSecond) {
        if (lastSecond != null && isPlayer) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    val imagePicker = rememberImagePicker(
        onImagePicked = { jpeg ->
            hintImageFailure = null
            viewModel.onHintImagePicked(jpeg = jpeg)
        },
        onFailed = { failure -> hintImageFailure = failure },
    )
    // What each player typed or turned for each mission, until answered right
    val answerDrafts = remember { mutableStateMapOf<String, String>() }
    // The last wrong answer, told under its mission until the answer changes
    var wrongAnswer by remember { mutableStateOf<WrongAnswer?>(null) }
    val hapticFeedback = LocalHapticFeedback.current
    val rightAnswerMessage = stringResource(Res.string.mission_answer_right)
    val hintReceivedMessage = stringResource(Res.string.hint_received)
    val seeHintLabel = stringResource(Res.string.action_see_hint)
    // The hints, brought into sight from the message that tells one arrived
    val hintsBringIntoViewRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    val snackbarState = rememberESSnackbarState()
    val errorMessages = gameErrorMessages()

    // Shown again, the chat closed over it: its messages were read there
    LaunchedEffect(viewModel) {
        viewModel.onShown()
    }

    // Back from the background, the clock of the device may have moved: the offset is estimated again
    LifecycleResumeEffect(viewModel) {
        viewModel.onResumed()
        onPauseOrDispose {}
    }

    fun closeDialogs() {
        playerIdToKick = null
        minutesToAdd = null
        isEndDialogShown = false
        isEndWon = null
        isLeaveDialogShown = false
        isDeleteDialogShown = false
        missionIdToValidate = null
        isHintDialogShown = false
        hintIdToDelete = null
        hintIdToCancelTrigger = null
    }

    ObserveEvents(viewModel.event) { event ->
        when (event) {
            PlayEvent.Closed -> {
                // Closed first: a dialog is a window of its own, which would stay during the transition
                closeDialogs()
                navigateHome()
            }
            PlayEvent.ActionFinished -> closeDialogs()
            // The sheet of a hint opens empty, whatever the last one held: its text, its image, its error
            PlayEvent.HintSheetOpened -> {
                hintDraft = ""
                hintImageFailure = null
                isHintDialogShown = true
            }
            is PlayEvent.ShowError -> scope.launch { snackbarState.show(message = errorMessages.getValue(event.error)) }
            is PlayEvent.AnswerChecked -> if (event.isCorrect) {
                // A right answer is done with: its mission shows solved
                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                answerDrafts.remove(event.missionId)
                if (wrongAnswer?.missionId == event.missionId) wrongAnswer = null
                scope.launch { snackbarState.show(message = rightAnswerMessage) }
            } else {
                // A wrong answer stays, to be corrected, and is told under its mission
                hapticFeedback.performHapticFeedback(HapticFeedbackType.Reject)
                wrongAnswer = WrongAnswer(missionId = event.missionId, attempt = (wrongAnswer?.attempt ?: 0) + 1)
            }
            // The phone already rang and vibrated, from the ViewModel. The message stays longer, for its
            // action. No message is awaited here: the events after it would wait for it to go
            PlayEvent.HintReceived -> scope.launch {
                if (snackbarState.show(message = hintReceivedMessage, actionLabel = seeHintLabel)) {
                    hintsBringIntoViewRequester.bringIntoView()
                }
            }
            PlayEvent.HintSent -> hintDraft = ""
            is PlayEvent.MissionScanned -> scope.launch {
                snackbarState.show(
                    message = getString(
                        if (event.scan.result == QrScanResult.SOLVED) Res.string.mission_solved_notice else Res.string.mission_unlocked_notice,
                        event.scan.missionTitle,
                    ),
                )
            }
        }
    }

    val isActing = uiState.action != null
    // A player who left meanwhile is no longer to exclude: the dialog goes with them
    // The phone stays awake until the game is over: a locked phone hears neither hints nor sounds
    if ((uiState.state as? GameState.Available)?.game?.status != GameStatus.FINISHED) {
        KeepScreenOn()
    }

    val playerToKick = (uiState.state as? GameState.Available)?.players?.firstOrNull { player ->
        player.userId == playerIdToKick
    }

    // A mission deleted meanwhile is no longer to validate: the dialog goes with it
    val missionToValidate = uiState.missions?.firstOrNull { mission -> mission.id == missionIdToValidate }

    // A hint removed meanwhile is no longer to remove: the dialog goes with it
    val hintToDelete = uiState.hints?.firstOrNull { hint -> hint.id == hintIdToDelete }
    val hintToCancelTrigger = uiState.preparedHints?.firstOrNull { hint -> hint.id == hintIdToCancelTrigger }

    PlayScreen(
        uiState = uiState,
        playerToKick = playerToKick,
        minutesToAdd = minutesToAdd,
        isEndDialogShown = isEndDialogShown,
        isEndWon = isEndWon,
        isLeaveDialogShown = isLeaveDialogShown,
        isDeleteDialogShown = isDeleteDialogShown,
        missionToValidate = missionToValidate,
        hintDraft = if (isHintDialogShown) hintDraft else null,
        hintToDelete = hintToDelete,
        hintToCancelTrigger = hintToCancelTrigger,
        canTakePhoto = imagePicker.canTakePhoto,
        hintImageError = when (hintImageFailure) {
            ImagePickerFailure.UNREADABLE -> stringResource(Res.string.error_image_unreadable)
            ImagePickerFailure.CAMERA_DENIED -> stringResource(Res.string.error_camera_denied)
            null -> null
        },
        hintImageToView = hintIdToView?.let { hintId -> uiState.hintImages[hintId] },
        isIntroShown = isIntroShown,
        onReadIntroClicked = { isIntroShown = true },
        onIntroDismissed = { isIntroShown = false },
        answerDrafts = answerDrafts,
        hintsBringIntoViewRequester = hintsBringIntoViewRequester,
        snackbarState = snackbarState,
        onBackClicked = navigateBack,
        onHomeClicked = navigateHome,
        onChatClicked = {
            viewModel.onChatOpened()
            navigateToChat()
        },
        onJournalClicked = navigateToJournal,
        onScanClicked = navigateToScan,
        onSoundToggled = viewModel::onSoundToggled,
        onAnswerChanged = { missionId, answer ->
            answerDrafts[missionId] = answer
            if (wrongAnswer?.missionId == missionId) wrongAnswer = null
        },
        wrongAnswer = wrongAnswer,
        onAnswerSubmitted = viewModel::onAnswerSubmitted,
        onAddMissionClicked = { navigateToEditMission(null) },
        onMissionClicked = { missionId -> navigateToEditMission(missionId) },
        onUnlockClicked = viewModel::onUnlockClicked,
        onValidateClicked = { missionId -> missionIdToValidate = missionId },
        onValidateDismissed = { if (!isActing) missionIdToValidate = null },
        onValidateConfirmed = { missionToValidate?.let { mission -> viewModel.onValidateConfirmed(missionId = mission.id) } },
        onSendHintClicked = viewModel::onSendHintClicked,
        onPickImageClicked = imagePicker::pickFromGallery,
        onTakePhotoClicked = imagePicker::takePhoto,
        onHintImageRemoved = viewModel::onHintImageRemoved,
        onHintImageClicked = { hintId -> hintIdToView = hintId },
        onHintImageRetried = viewModel::onHintImageRetried,
        onPreparedHintSendClicked = viewModel::onPreparedHintSendClicked,
        onHintTyped = viewModel::onHintTyped,
        onCancelHintTriggerClicked = { hintId -> hintIdToCancelTrigger = hintId },
        onCancelHintTriggerDismissed = { if (!isActing) hintIdToCancelTrigger = null },
        onCancelHintTriggerConfirmed = { hintToCancelTrigger?.let { hint -> viewModel.onHintTriggerCancelConfirmed(hintId = hint.id) } },
        onHintImageDismissed = { hintIdToView = null },
        onHintDraftChanged = { text ->
            hintDraft = text
            viewModel.onHintDraftEdited()
        },
        onSendHintDismissed = { if (!isActing) isHintDialogShown = false },
        onSendHintConfirmed = { viewModel.onHintSendClicked(text = hintDraft) },
        onDeleteHintClicked = { hintId -> hintIdToDelete = hintId },
        onDeleteHintDismissed = { if (!isActing) hintIdToDelete = null },
        onDeleteHintConfirmed = { hintToDelete?.let { hint -> viewModel.onHintDeleteConfirmed(hintId = hint.id) } },
        onPauseClicked = viewModel::onPauseClicked,
        onResumeClicked = viewModel::onResumeClicked,
        onAddTimeClicked = { minutesToAdd = DEFAULT_MINUTES_TO_ADD },
        onMinutesToAddChanged = { minutes -> minutesToAdd = minutes },
        onAddTimeDismissed = { if (!isActing) minutesToAdd = null },
        onAddTimeConfirmed = { minutesToAdd?.let(viewModel::onAddTimeConfirmed) },
        onEndClicked = {
            isEndWon = null
            viewModel.onEndResultEdited()
            isEndDialogShown = true
        },
        onEndResultChosen = { isWon ->
            isEndWon = isWon
            viewModel.onEndResultEdited()
        },
        onEndDismissed = { if (!isActing) isEndDialogShown = false },
        onEndConfirmed = { viewModel.onEndConfirmed(isWon = isEndWon) },
        onKickClicked = { player -> playerIdToKick = player.userId },
        onKickDismissed = { if (!isActing) playerIdToKick = null },
        onKickConfirmed = { playerToKick?.let { player -> viewModel.onKickConfirmed(playerId = player.userId) } },
        onLeaveClicked = { isLeaveDialogShown = true },
        onLeaveDismissed = { if (!isActing) isLeaveDialogShown = false },
        onLeaveConfirmed = viewModel::onLeaveConfirmed,
        onDeleteClicked = { isDeleteDialogShown = true },
        onDeleteDismissed = { if (!isActing) isDeleteDialogShown = false },
        onDeleteConfirmed = viewModel::onDeleteConfirmed,
    )
}

// The last seconds of a game, each felt on the phone of a player
private const val LAST_SECONDS_FELT = 10L
