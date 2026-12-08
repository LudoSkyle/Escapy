package fr.skyle.escapy.ui.screen.play.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fr.skyle.escapy.designsystem.core.bottomsheet.ESBottomSheet
import fr.skyle.escapy.designsystem.core.bottomsheet.ESBottomSheetDefaults
import fr.skyle.escapy.designsystem.core.button.ESButton
import fr.skyle.escapy.designsystem.core.button.ESButtonDefaults
import fr.skyle.escapy.designsystem.core.card.ESCard
import fr.skyle.escapy.designsystem.core.card.ESCardDefaults
import fr.skyle.escapy.designsystem.core.choice.ESChoiceRow
import fr.skyle.escapy.designsystem.core.choice.ESChoiceRowDefaults
import fr.skyle.escapy.designsystem.core.dialog.ESDialog
import fr.skyle.escapy.designsystem.core.dialog.ESDialogDefaults
import fr.skyle.escapy.designsystem.core.divider.ESDivider
import fr.skyle.escapy.designsystem.core.iconbutton.ESIconButton
import fr.skyle.escapy.designsystem.core.iconbutton.ESIconButtonDefaults
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicator
import fr.skyle.escapy.designsystem.core.progress.ESProgressIndicatorDefaults
import fr.skyle.escapy.designsystem.core.row.ESRow
import fr.skyle.escapy.designsystem.core.row.ESRowDefaults
import fr.skyle.escapy.designsystem.core.screenstructure.ESScreenStructure
import fr.skyle.escapy.designsystem.core.screenstructure.ESScreenStructureDefaults
import fr.skyle.escapy.designsystem.core.snackbar.ESSnackbarState
import fr.skyle.escapy.designsystem.core.snackbar.rememberESSnackbarState
import fr.skyle.escapy.designsystem.core.stepper.ESStepper
import fr.skyle.escapy.designsystem.core.stepper.ESStepperDefaults
import fr.skyle.escapy.designsystem.core.text.ESText
import fr.skyle.escapy.designsystem.core.topappbar.ESTopAppBar
import fr.skyle.escapy.designsystem.theme.ESTheme
import fr.skyle.escapy.domain.model.Game
import fr.skyle.escapy.domain.model.GameEnd
import fr.skyle.escapy.domain.model.GameMember
import fr.skyle.escapy.domain.model.GameRecap
import fr.skyle.escapy.domain.model.GameResult
import fr.skyle.escapy.domain.model.GameState
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.domain.model.GameTimer
import fr.skyle.escapy.domain.model.Hint
import fr.skyle.escapy.domain.model.Mission
import fr.skyle.escapy.domain.model.MissionRecap
import fr.skyle.escapy.domain.model.PreparedHint
import fr.skyle.escapy.domain.model.StoryCharacter
import fr.skyle.escapy.platform.motion.isReduceMotionRequested
import fr.skyle.escapy.resources.Res
import fr.skyle.escapy.resources.action_add
import fr.skyle.escapy.resources.action_add_time
import fr.skyle.escapy.resources.action_add_time_short
import fr.skyle.escapy.resources.action_back_to_home
import fr.skyle.escapy.resources.action_cancel
import fr.skyle.escapy.resources.action_cancel_hint_trigger
import fr.skyle.escapy.resources.action_delete_hint
import fr.skyle.escapy.resources.action_end_game
import fr.skyle.escapy.resources.action_keep_hint_trigger
import fr.skyle.escapy.resources.action_keep_playing
import fr.skyle.escapy.resources.action_kick
import fr.skyle.escapy.resources.action_leave
import fr.skyle.escapy.resources.action_leave_game
import fr.skyle.escapy.resources.action_mute_sounds
import fr.skyle.escapy.resources.action_pause
import fr.skyle.escapy.resources.action_read_intro
import fr.skyle.escapy.resources.action_remove
import fr.skyle.escapy.resources.action_remove_from_history
import fr.skyle.escapy.resources.action_resume
import fr.skyle.escapy.resources.action_scan_mission_qr_code
import fr.skyle.escapy.resources.action_send
import fr.skyle.escapy.resources.action_send_hint
import fr.skyle.escapy.resources.action_unmute_sounds
import fr.skyle.escapy.resources.action_validate
import fr.skyle.escapy.resources.add_time_dialog_message
import fr.skyle.escapy.resources.add_time_fewer
import fr.skyle.escapy.resources.add_time_minutes
import fr.skyle.escapy.resources.add_time_more
import fr.skyle.escapy.resources.cancel_hint_trigger_dialog_message
import fr.skyle.escapy.resources.cancel_hint_trigger_dialog_title
import fr.skyle.escapy.resources.chat_preview_empty
import fr.skyle.escapy.resources.chat_preview_empty_master
import fr.skyle.escapy.resources.chat_preview_message
import fr.skyle.escapy.resources.chat_title
import fr.skyle.escapy.resources.chat_unread
import fr.skyle.escapy.resources.delete_hint_dialog_message
import fr.skyle.escapy.resources.delete_hint_dialog_title
import fr.skyle.escapy.resources.end_game_defeat
import fr.skyle.escapy.resources.end_game_defeat_supporting
import fr.skyle.escapy.resources.end_game_dialog_message
import fr.skyle.escapy.resources.end_game_dialog_title
import fr.skyle.escapy.resources.end_game_result_missing
import fr.skyle.escapy.resources.end_game_victory
import fr.skyle.escapy.resources.end_game_victory_supporting
import fr.skyle.escapy.resources.game_status_paused
import fr.skyle.escapy.resources.ic_qr_code_scanner
import fr.skyle.escapy.resources.ic_volume_off
import fr.skyle.escapy.resources.ic_volume_up
import fr.skyle.escapy.resources.journal_preview_empty
import fr.skyle.escapy.resources.journal_title
import fr.skyle.escapy.resources.kick_player_dialog_message
import fr.skyle.escapy.resources.kick_player_dialog_title
import fr.skyle.escapy.resources.leave_game_dialog_message
import fr.skyle.escapy.resources.leave_game_dialog_title
import fr.skyle.escapy.resources.logo_keyhole
import fr.skyle.escapy.resources.play_ended_by_master
import fr.skyle.escapy.resources.play_ended_title
import fr.skyle.escapy.resources.play_lost_title
import fr.skyle.escapy.resources.play_paused
import fr.skyle.escapy.resources.play_recap_added
import fr.skyle.escapy.resources.play_recap_by_mission
import fr.skyle.escapy.resources.play_recap_hints
import fr.skyle.escapy.resources.play_recap_messages
import fr.skyle.escapy.resources.play_recap_mission_closed
import fr.skyle.escapy.resources.play_recap_mission_unsolved
import fr.skyle.escapy.resources.play_recap_mission_wrong_answers
import fr.skyle.escapy.resources.play_recap_missions_solved
import fr.skyle.escapy.resources.play_recap_played
import fr.skyle.escapy.resources.play_recap_wrong_answers
import fr.skyle.escapy.resources.play_time_left
import fr.skyle.escapy.resources.play_time_up_message
import fr.skyle.escapy.resources.play_time_up_title
import fr.skyle.escapy.resources.play_won_message
import fr.skyle.escapy.resources.play_won_title
import fr.skyle.escapy.resources.remove_from_history_dialog_message
import fr.skyle.escapy.resources.remove_from_history_dialog_title
import fr.skyle.escapy.resources.send_hint_dialog_message
import fr.skyle.escapy.resources.validate_mission_dialog_message
import fr.skyle.escapy.resources.validate_mission_dialog_title
import fr.skyle.escapy.resources.waiting_room_deleted
import fr.skyle.escapy.resources.waiting_room_excluded
import fr.skyle.escapy.ui.core.error.message
import fr.skyle.escapy.ui.core.game.CharacterSignature
import fr.skyle.escapy.ui.core.game.CountdownDialog
import fr.skyle.escapy.ui.core.game.GameMembers
import fr.skyle.escapy.ui.core.game.IntroDialog
import fr.skyle.escapy.ui.core.game.durationText
import fr.skyle.escapy.ui.core.game.memberName
import fr.skyle.escapy.ui.core.game.shownAuthor
import fr.skyle.escapy.ui.core.game.timerSpokenText
import fr.skyle.escapy.ui.core.game.timerText
import fr.skyle.escapy.ui.core.hint.HintComposer
import fr.skyle.escapy.ui.core.hint.HintImageViewer
import fr.skyle.escapy.ui.core.hint.HintsSection
import fr.skyle.escapy.ui.core.hint.PreparedHintsSection
import fr.skyle.escapy.ui.core.hint.TypedText
import fr.skyle.escapy.ui.core.journal.journalEntryText
import fr.skyle.escapy.ui.core.mission.MissionsSection
import fr.skyle.escapy.ui.core.mission.WrongAnswer
import fr.skyle.escapy.ui.screen.play.ui.PlayViewModel.PlayAction
import fr.skyle.escapy.ui.screen.play.ui.PlayViewModel.PlayUIState
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The minutes the game master may add at once, one step of the stepper each. */
internal val ADDED_MINUTES_CHOICES = listOf(1, 2, 3, 5, 10, 15, 20, 30, 45, 60)

/** The most minutes added to a game in all, as the server allows. */
internal const val ADDED_MINUTES_TOTAL_MAX = 180

@Composable
fun PlayScreen(
    uiState: PlayUIState,
    playerToKick: GameMember?,
    // The minutes the add-time dialog shows, or null when it is closed
    minutesToAdd: Int?,
    isEndDialogShown: Boolean,
    // How the game master chose to end the game, null until chosen: true for a victory
    isEndWon: Boolean?,
    isLeaveDialogShown: Boolean,
    isDeleteDialogShown: Boolean,
    // The mission the validation dialog is about, or null when it is closed
    missionToValidate: Mission?,
    // The text of the hint to send, or null when its dialog is closed
    hintDraft: String?,
    // The hint the removal dialog is about, or null when it is closed
    hintToDelete: Hint?,
    // The prepared hint whose sending on its own the cancel dialog is about, or null when it is closed
    hintToCancelTrigger: PreparedHint?,
    // Whether the device has a camera for the image of a hint, and why the last image did not come
    canTakePhoto: Boolean,
    hintImageError: String?,
    // The image of a hint shown full screen, or null
    hintImageToView: ByteArray?,
    // The intro of the game over the screen, when it has one
    isIntroShown: Boolean,
    onReadIntroClicked: () -> Unit,
    onIntroDismissed: () -> Unit,
    answerDrafts: Map<String, String>,
    // The last wrong answer of the player, told under its mission
    wrongAnswer: WrongAnswer?,
    // Brings the hints into sight, from the message that tells one arrived
    hintsBringIntoViewRequester: BringIntoViewRequester,
    snackbarState: ESSnackbarState,
    onBackClicked: () -> Unit,
    onHomeClicked: () -> Unit,
    onChatClicked: () -> Unit,
    onJournalClicked: () -> Unit,
    onScanClicked: () -> Unit,
    onSoundToggled: () -> Unit,
    onAnswerChanged: (missionId: String, answer: String) -> Unit,
    onAnswerSubmitted: (missionId: String, answer: String) -> Unit,
    onAddMissionClicked: () -> Unit,
    onMissionClicked: (missionId: String) -> Unit,
    onUnlockClicked: (missionId: String) -> Unit,
    onValidateClicked: (missionId: String) -> Unit,
    onValidateDismissed: () -> Unit,
    onValidateConfirmed: () -> Unit,
    onSendHintClicked: () -> Unit,
    onHintDraftChanged: (String) -> Unit,
    onSendHintDismissed: () -> Unit,
    onSendHintConfirmed: () -> Unit,
    onDeleteHintClicked: (hintId: String) -> Unit,
    onDeleteHintDismissed: () -> Unit,
    onDeleteHintConfirmed: () -> Unit,
    onPickImageClicked: () -> Unit,
    onTakePhotoClicked: () -> Unit,
    onHintImageRemoved: () -> Unit,
    onHintImageClicked: (hintId: String) -> Unit,
    onHintImageRetried: (hintId: String) -> Unit,
    onHintImageDismissed: () -> Unit,
    onPreparedHintSendClicked: (hintId: String) -> Unit,
    onHintTyped: (hintId: String) -> Unit,
    onCancelHintTriggerClicked: (hintId: String) -> Unit,
    onCancelHintTriggerDismissed: () -> Unit,
    onCancelHintTriggerConfirmed: () -> Unit,
    onPauseClicked: () -> Unit,
    onResumeClicked: () -> Unit,
    onAddTimeClicked: () -> Unit,
    onMinutesToAddChanged: (Int) -> Unit,
    onAddTimeDismissed: () -> Unit,
    onAddTimeConfirmed: () -> Unit,
    onEndClicked: () -> Unit,
    onEndResultChosen: (isWon: Boolean) -> Unit,
    onEndDismissed: () -> Unit,
    onEndConfirmed: () -> Unit,
    onKickClicked: (GameMember) -> Unit,
    onKickDismissed: () -> Unit,
    onKickConfirmed: () -> Unit,
    onLeaveClicked: () -> Unit,
    onLeaveDismissed: () -> Unit,
    onLeaveConfirmed: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDeleteDismissed: () -> Unit,
    onDeleteConfirmed: () -> Unit,
) {
    val state = uiState.state

    ESScreenStructure(
        style = ESScreenStructureDefaults.Style.STANDARD,
        topBar = {
            val playedGame = (state as? GameState.Available)?.game
            ESTopAppBar(
                title = playedGame?.title.orEmpty(),
                onBackClick = onBackClicked,
                actions = {
                    // For a player: the sounds of the game, muted or not on this phone
                    if (playedGame != null && !playedGame.isMaster && playedGame.status != GameStatus.FINISHED) {
                        ESIconButton(
                            icon = painterResource(if (uiState.isSoundMuted) Res.drawable.ic_volume_off else Res.drawable.ic_volume_up),
                            contentDescription = stringResource(
                                if (uiState.isSoundMuted) Res.string.action_unmute_sounds else Res.string.action_mute_sounds,
                            ),
                            onClick = onSoundToggled,
                            style = ESIconButtonDefaults.Style.STANDARD,
                            size = ESIconButtonDefaults.Size.MEDIUM,
                        )
                    }
                    // A QR code found in the house, of a mission or of what unlocks one, scanned here
                    if (playedGame != null && playedGame.status != GameStatus.FINISHED) {
                        ESIconButton(
                            icon = painterResource(Res.drawable.ic_qr_code_scanner),
                            contentDescription = stringResource(Res.string.action_scan_mission_qr_code),
                            onClick = onScanClicked,
                            style = ESIconButtonDefaults.Style.STANDARD,
                            size = ESIconButtonDefaults.Size.MEDIUM,
                        )
                    }
                },
            )
        },
        snackbarState = snackbarState,
    ) { padding ->
        val game = (state as? GameState.Available)?.game
        val scrollState = rememberScrollState()
        val timerCollapse = remember(scrollState) { TimerCollapse(scrollState = scrollState) }
        LaunchedEffect(timerCollapse) {
            snapshotFlow { scrollState.value to scrollState.maxValue }.collect { timerCollapse.update() }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            // Always in sight while the game is played: the content scrolls under it
            val isTimerShown = game != null && game.status != GameStatus.FINISHED
            if (game != null && isTimerShown) {
                TimerCard(
                    modifier = Modifier.padding(start = ESTheme.spacing.l, end = ESTheme.spacing.l, top = ESTheme.spacing.l),
                    game = game,
                    uiState = uiState,
                    collapse = timerCollapse,
                    onPauseClicked = onPauseClicked,
                    onResumeClicked = onResumeClicked,
                    onAddTimeClicked = onAddTimeClicked,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(ESTheme.spacing.l),
                ) {
                    when (state) {
                        null -> Loading()

                        is GameState.Available -> if (state.game.status == GameStatus.FINISHED) {
                            EndContent(
                                state = state,
                                uiState = uiState,
                                onHomeClicked = onHomeClicked,
                                onChatClicked = onChatClicked,
                                onJournalClicked = onJournalClicked,
                                onReadIntroClicked = onReadIntroClicked,
                                onDeleteHintClicked = onDeleteHintClicked,
                                onHintImageClicked = onHintImageClicked,
                                onHintImageRetried = onHintImageRetried,
                                onLeaveClicked = onLeaveClicked,
                                onDeleteClicked = onDeleteClicked,
                            )
                        } else {
                            PlayContent(
                                state = state,
                                uiState = uiState,
                                answerDrafts = answerDrafts,
                                wrongAnswer = wrongAnswer,
                                hintsBringIntoViewRequester = hintsBringIntoViewRequester,
                                onChatClicked = onChatClicked,
                                onJournalClicked = onJournalClicked,
                                onScanClicked = onScanClicked,
                                onReadIntroClicked = onReadIntroClicked,
                                onAnswerChanged = onAnswerChanged,
                                onAnswerSubmitted = onAnswerSubmitted,
                                onAddMissionClicked = onAddMissionClicked,
                                onMissionClicked = onMissionClicked,
                                onUnlockClicked = onUnlockClicked,
                                onValidateClicked = onValidateClicked,
                                onSendHintClicked = onSendHintClicked,
                                onPreparedHintSendClicked = onPreparedHintSendClicked,
                                onHintTyped = onHintTyped,
                                onCancelHintTriggerClicked = onCancelHintTriggerClicked,
                                onDeleteHintClicked = onDeleteHintClicked,
                                onHintImageClicked = onHintImageClicked,
                                onHintImageRetried = onHintImageRetried,
                                onEndClicked = onEndClicked,
                                onKickClicked = onKickClicked,
                                onLeaveClicked = onLeaveClicked,
                            )
                        }

                        GameState.Deleted, GameState.Excluded -> {
                            ESText(
                                modifier = Modifier.fillMaxWidth(),
                                text = stringResource(
                                    if (state == GameState.Deleted) Res.string.waiting_room_deleted else Res.string.waiting_room_excluded,
                                ),
                                style = ESTheme.typography.body,
                            )

                            Spacer(modifier = Modifier.height(ESTheme.spacing.l))

                            ESButton(
                                modifier = Modifier.fillMaxWidth(),
                                text = stringResource(Res.string.action_back_to_home),
                                onClick = onHomeClicked,
                                style = ESButtonDefaults.Style.PRIMARY,
                                size = ESButtonDefaults.Size.LARGE,
                            )
                        }
                    }
                }

                // The content fades out under the timer instead of being cut at its edge
                if (isTimerShown) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(ESTheme.spacing.l)
                            .background(Brush.verticalGradient(listOf(ESTheme.colors.background, Color.Transparent))),
                    )
                }
            }
        }
    }

    if (missionToValidate != null) {
        ESDialog(
            title = stringResource(Res.string.validate_mission_dialog_title),
            message = stringResource(Res.string.validate_mission_dialog_message),
            confirmText = stringResource(Res.string.action_validate),
            onConfirm = onValidateConfirmed,
            dismissText = stringResource(Res.string.action_cancel),
            onDismiss = onValidateDismissed,
            style = ESDialogDefaults.Style.STANDARD,
            isConfirmLoading = uiState.action == PlayAction.VALIDATE,
        )
    }

    if (hintDraft != null) {
        val isSending = uiState.action == PlayAction.SEND_HINT
        // From the bottom, over the keyboard: a short task with a text to type
        ESBottomSheet(
            title = stringResource(Res.string.action_send_hint),
            message = stringResource(Res.string.send_hint_dialog_message),
            confirmText = stringResource(Res.string.action_send),
            onConfirm = onSendHintConfirmed,
            dismissText = stringResource(Res.string.action_cancel),
            onDismiss = onSendHintDismissed,
            style = ESBottomSheetDefaults.Style.STANDARD,
            isConfirmLoading = isSending,
        ) {
            HintComposer(
                draft = hintDraft,
                image = uiState.hintImage,
                uploadProgress = uiState.hintUploadProgress,
                isSending = isSending,
                canTakePhoto = canTakePhoto,
                error = hintImageError,
                textError = uiState.hintTextError?.message(),
                onDraftChanged = onHintDraftChanged,
                onPickImageClicked = onPickImageClicked,
                onTakePhotoClicked = onTakePhotoClicked,
                onImageRemoved = onHintImageRemoved,
            )
        }
    }

    if (hintImageToView != null) {
        HintImageViewer(jpeg = hintImageToView, onDismiss = onHintImageDismissed)
    }

    val introGame = (state as? GameState.Available)?.game
    val intro = introGame?.intro
    // The count of the launch first, then the intro
    val countdown = uiState.countdown
    if (countdown != null) {
        CountdownDialog(second = countdown)
    } else if (isIntroShown && introGame != null && intro != null) {
        IntroDialog(title = introGame.title, intro = intro, onDismiss = onIntroDismissed)
    }

    if (hintToDelete != null) {
        ESDialog(
            title = stringResource(Res.string.delete_hint_dialog_title),
            message = stringResource(Res.string.delete_hint_dialog_message),
            confirmText = stringResource(Res.string.action_delete_hint),
            onConfirm = onDeleteHintConfirmed,
            dismissText = stringResource(Res.string.action_cancel),
            onDismiss = onDeleteHintDismissed,
            style = ESDialogDefaults.Style.DESTRUCTIVE,
            isConfirmLoading = uiState.action == PlayAction.DELETE_HINT,
        )
    }

    if (hintToCancelTrigger != null) {
        ESDialog(
            title = stringResource(Res.string.cancel_hint_trigger_dialog_title),
            message = stringResource(Res.string.cancel_hint_trigger_dialog_message),
            confirmText = stringResource(Res.string.action_cancel_hint_trigger),
            onConfirm = onCancelHintTriggerConfirmed,
            dismissText = stringResource(Res.string.action_keep_hint_trigger),
            onDismiss = onCancelHintTriggerDismissed,
            style = ESDialogDefaults.Style.STANDARD,
            isConfirmLoading = uiState.action == PlayAction.CANCEL_HINT_TRIGGER,
        )
    }

    PlayDialogs(
        uiState = uiState,
        playerToKick = playerToKick,
        minutesToAdd = minutesToAdd,
        isEndDialogShown = isEndDialogShown,
        isEndWon = isEndWon,
        isLeaveDialogShown = isLeaveDialogShown,
        isDeleteDialogShown = isDeleteDialogShown,
        onMinutesToAddChanged = onMinutesToAddChanged,
        onAddTimeDismissed = onAddTimeDismissed,
        onAddTimeConfirmed = onAddTimeConfirmed,
        onEndResultChosen = onEndResultChosen,
        onEndDismissed = onEndDismissed,
        onEndConfirmed = onEndConfirmed,
        onKickDismissed = onKickDismissed,
        onKickConfirmed = onKickConfirmed,
        onLeaveDismissed = onLeaveDismissed,
        onLeaveConfirmed = onLeaveConfirmed,
        onDeleteDismissed = onDeleteDismissed,
        onDeleteConfirmed = onDeleteConfirmed,
    )
}

@Composable
private fun Loading() {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        ESProgressIndicator(
            style = ESProgressIndicatorDefaults.Style.PRIMARY,
            size = ESProgressIndicatorDefaults.Size.LARGE,
        )
    }
}

@Composable
private fun PlayContent(
    state: GameState.Available,
    uiState: PlayUIState,
    answerDrafts: Map<String, String>,
    wrongAnswer: WrongAnswer?,
    hintsBringIntoViewRequester: BringIntoViewRequester,
    onChatClicked: () -> Unit,
    onJournalClicked: () -> Unit,
    onScanClicked: () -> Unit,
    onReadIntroClicked: () -> Unit,
    onAnswerChanged: (missionId: String, answer: String) -> Unit,
    onAnswerSubmitted: (missionId: String, answer: String) -> Unit,
    onAddMissionClicked: () -> Unit,
    onMissionClicked: (missionId: String) -> Unit,
    onUnlockClicked: (missionId: String) -> Unit,
    onValidateClicked: (missionId: String) -> Unit,
    onSendHintClicked: () -> Unit,
    onPreparedHintSendClicked: (hintId: String) -> Unit,
    onHintTyped: (hintId: String) -> Unit,
    onCancelHintTriggerClicked: (hintId: String) -> Unit,
    onDeleteHintClicked: (hintId: String) -> Unit,
    onHintImageClicked: (hintId: String) -> Unit,
    onHintImageRetried: (hintId: String) -> Unit,
    onEndClicked: () -> Unit,
    onKickClicked: (GameMember) -> Unit,
    onLeaveClicked: () -> Unit,
) {
    val game = state.game

    val missions: @Composable () -> Unit = {
        MissionsSection(
            missions = uiState.missions,
            isMaster = game.isMaster,
            isStarted = true,
            answerDrafts = answerDrafts,
            answeringMissionId = uiState.answeringMissionId,
            actionMissionId = uiState.actionMissionId,
            onAnswerChanged = onAnswerChanged,
            onAnswerSubmitted = onAnswerSubmitted,
            onAddMissionClicked = onAddMissionClicked,
            onMissionClicked = onMissionClicked,
            onUnlockClicked = onUnlockClicked,
            onValidateClicked = onValidateClicked,
            onScanClicked = onScanClicked,
            wrongAnswer = wrongAnswer,
        )
    }

    val hints: @Composable () -> Unit = {
        HintsSection(
            modifier = Modifier.bringIntoViewRequester(hintsBringIntoViewRequester),
            hints = uiState.hints,
            isMaster = game.isMaster,
            canSend = true,
            deletingHintId = uiState.actionHintId,
            hintImages = uiState.hintImages,
            failedHintImageIds = uiState.failedHintImageIds,
            hintLimit = game.hintLimit,
            sentHintCount = game.sentHintCount,
            typedHintIds = uiState.typedHintIds,
            onHintTyped = onHintTyped,
            onSendHintClicked = onSendHintClicked,
            onDeleteHintClicked = onDeleteHintClicked,
            onHintImageClicked = onHintImageClicked,
            onHintImageRetried = onHintImageRetried,
            character = game.character,
        )
    }

    if (game.isMaster) {
        // What the game master does all game long first: the chat, the journal, the hints. The missions
        // and the members after; the end of the game last, out of the way of the frequent gestures
        ChatCard(uiState = uiState, game = game, onClick = onChatClicked)

        Spacer(modifier = Modifier.height(ESTheme.spacing.s))

        JournalCard(uiState = uiState, onClick = onJournalClicked)

        Spacer(modifier = Modifier.height(ESTheme.spacing.l))

        // A game made from a scenario: its hints prepared, sent in one gesture or on their own
        if (!uiState.preparedHints.isNullOrEmpty()) {
            PreparedHintsSection(
                hints = uiState.preparedHints,
                hintImages = uiState.hintImages,
                failedHintImageIds = uiState.failedHintImageIds,
                actingHintId = uiState.actionHintId.takeIf { uiState.action == PlayAction.SEND_PREPARED_HINT },
                onImageClicked = onHintImageClicked,
                onImageRetried = onHintImageRetried,
                missionTitles = uiState.missions.orEmpty().associate { mission -> mission.id to mission.title },
                solvedMissionIds = uiState.solvedMissionIds,
                onSendClicked = onPreparedHintSendClicked,
                onCancelTriggerClicked = onCancelHintTriggerClicked,
            )

            Spacer(modifier = Modifier.height(ESTheme.spacing.l))
        }

        hints()

        Spacer(modifier = Modifier.height(ESTheme.spacing.l))

        missions()

        Spacer(modifier = Modifier.height(ESTheme.spacing.l))

        GameMembers(master = game.master, players = state.players, noPlayersText = null, onKickClicked = onKickClicked)

        game.intro?.let {
            Spacer(modifier = Modifier.height(ESTheme.spacing.l))

            IntroCard(onClick = onReadIntroClicked)
        }

        Spacer(modifier = Modifier.height(ESTheme.spacing.xl))

        ESButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.action_end_game),
            onClick = onEndClicked,
            style = ESButtonDefaults.Style.DESTRUCTIVE_TEXT,
            size = ESButtonDefaults.Size.MEDIUM,
        )
    } else {
        game.intro?.let {
            IntroCard(onClick = onReadIntroClicked)

            Spacer(modifier = Modifier.height(ESTheme.spacing.s))
        }

        ChatCard(uiState = uiState, game = game, onClick = onChatClicked)

        Spacer(modifier = Modifier.height(ESTheme.spacing.l))

        missions()

        Spacer(modifier = Modifier.height(ESTheme.spacing.l))

        hints()

        Spacer(modifier = Modifier.height(ESTheme.spacing.l))

        GameMembers(master = game.master, players = state.players, noPlayersText = null)

        Spacer(modifier = Modifier.height(ESTheme.spacing.xl))

        ESButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.action_leave_game),
            onClick = onLeaveClicked,
            style = ESButtonDefaults.Style.SECONDARY,
            size = ESButtonDefaults.Size.LARGE,
            isLoading = uiState.action == PlayAction.LEAVE,
        )
    }
}

/**
 * The time left, large enough to be read from across the room, with the controls of the game master
 * under it. Once the content scrolls ([TimerCollapse]), a line: the time, still in sight.
 */
@Composable
private fun TimerCard(
    game: Game,
    uiState: PlayUIState,
    collapse: TimerCollapse,
    onPauseClicked: () -> Unit,
    onResumeClicked: () -> Unit,
    onAddTimeClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPaused = game.status == GameStatus.PAUSED
    val remaining = uiState.remaining
    // The time left of a running game, if any, zero until the server ends it
    val running = remaining?.takeIf { game.status == GameStatus.RUNNING }
    // The last minutes in red, zero included; the last one beats with each second
    val isTense = running != null && running <= TENSE_TIME
    val timeColor = when {
        isPaused -> ESTheme.colors.textSecondary
        isTense -> ESTheme.colors.error
        else -> ESTheme.colors.primary
    }
    val beat = remember { Animatable(1f) }
    val beatSecond = running?.takeIf { it > Duration.ZERO && it <= BEATING_TIME }?.inWholeSeconds
    LaunchedEffect(beatSecond) {
        if (beatSecond != null && !isReduceMotionRequested()) {
            beat.snapTo(BEAT_SCALE)
            beat.animateTo(targetValue = 1f, animationSpec = tween(durationMillis = BEAT_MS))
        }
    }
    val beating = Modifier.graphicsLayer {
        scaleX = beat.value
        scaleY = beat.value
    }
    ESCard(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        style = ESCardDefaults.Style.STANDARD,
    ) {
        if (collapse.isCollapsed) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { size -> collapse.collapsedHeight = size.height }
                    .padding(horizontal = ESTheme.spacing.m, vertical = ESTheme.spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ESText(
                    modifier = Modifier.weight(1f),
                    text = stringResource(if (isPaused) Res.string.game_status_paused else Res.string.play_time_left),
                    style = ESTheme.typography.caption,
                    color = ESTheme.colors.textSecondary,
                )

                if (remaining != null) {
                    val spoken = timerSpokenText(duration = remaining)
                    ESText(
                        modifier = beating.semantics { contentDescription = spoken },
                        text = timerText(duration = remaining),
                        style = ESTheme.typography.title,
                        color = timeColor,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { size -> collapse.expandedHeight = size.height }
                    .padding(ESTheme.spacing.m),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ESText(
                    text = stringResource(Res.string.play_time_left),
                    style = ESTheme.typography.caption,
                    color = ESTheme.colors.textSecondary,
                )

                Spacer(modifier = Modifier.height(ESTheme.spacing.xs))

                if (remaining == null) {
                    ESProgressIndicator(
                        style = ESProgressIndicatorDefaults.Style.PRIMARY,
                        size = ESProgressIndicatorDefaults.Size.LARGE,
                    )
                } else {
                    val spoken = timerSpokenText(duration = remaining)
                    ESText(
                        // Said as a duration; not a live region, which would speak every second
                        modifier = beating.semantics { contentDescription = spoken },
                        text = timerText(duration = remaining),
                        style = ESTheme.typography.display,
                        color = timeColor,
                    )
                }

                if (isPaused) {
                    Spacer(modifier = Modifier.height(ESTheme.spacing.xs))

                    ESText(
                        // Told by a screen reader as soon as the game master pauses
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        text = stringResource(if (game.isMaster) Res.string.game_status_paused else Res.string.play_paused),
                        style = ESTheme.typography.label,
                        color = ESTheme.colors.textPrimary,
                    )
                }

                if (game.isMaster) {
                    Spacer(modifier = Modifier.height(ESTheme.spacing.m))

                    TimerControls(
                        game = game,
                        uiState = uiState,
                        onPauseClicked = onPauseClicked,
                        onResumeClicked = onResumeClicked,
                        onAddTimeClicked = onAddTimeClicked,
                    )
                }
            }
        }
    }
}

// The time left from which the timer turns red, and from which it beats with each second
private val TENSE_TIME = 5.minutes
private val BEATING_TIME = 1.minutes
private const val BEAT_SCALE = 1.08f
private const val BEAT_MS = 400

/**
 * Pause or resume, and add time: the game master's hold on the timer, side by side, or one under the
 * other with a large text, where a label would break in the middle of a word.
 */
@Composable
private fun TimerControls(
    game: Game,
    uiState: PlayUIState,
    onPauseClicked: () -> Unit,
    onResumeClicked: () -> Unit,
    onAddTimeClicked: () -> Unit,
) {
    val isPaused = game.status == GameStatus.PAUSED
    // Hidden once the server would refuse any more
    val canAddTime = game.timer.addedMinutes + ADDED_MINUTES_CHOICES.first() <= ADDED_MINUTES_TOTAL_MAX
    val pause: @Composable (Modifier) -> Unit = { modifier ->
        ESButton(
            modifier = modifier,
            text = stringResource(if (isPaused) Res.string.action_resume else Res.string.action_pause),
            onClick = if (isPaused) onResumeClicked else onPauseClicked,
            style = ESButtonDefaults.Style.SECONDARY,
            size = ESButtonDefaults.Size.MEDIUM,
            isLoading = uiState.action == PlayAction.PAUSE || uiState.action == PlayAction.RESUME,
        )
    }
    val addTime: @Composable (Modifier) -> Unit = { modifier ->
        ESButton(
            modifier = modifier,
            // Short, beside the pause: the dialog it opens says it in full
            text = stringResource(Res.string.action_add_time_short),
            onClick = onAddTimeClicked,
            style = ESButtonDefaults.Style.SECONDARY,
            size = ESButtonDefaults.Size.MEDIUM,
        )
    }

    if (LocalDensity.current.fontScale < LARGE_FONT_SCALE) {
        Row(modifier = Modifier.fillMaxWidth()) {
            pause(Modifier.weight(1f))

            if (canAddTime) {
                Spacer(modifier = Modifier.width(ESTheme.spacing.s))

                addTime(Modifier.weight(1f))
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxWidth()) {
            pause(Modifier.fillMaxWidth())

            if (canAddTime) {
                Spacer(modifier = Modifier.height(ESTheme.spacing.s))

                addTime(Modifier.fillMaxWidth())
            }
        }
    }
}

/** From this text size on, the timer controls are one under the other. */
private const val LARGE_FONT_SCALE = 1.5f

@Composable
private fun EndContent(
    state: GameState.Available,
    uiState: PlayUIState,
    onHomeClicked: () -> Unit,
    onChatClicked: () -> Unit,
    onJournalClicked: () -> Unit,
    onReadIntroClicked: () -> Unit,
    onDeleteHintClicked: (hintId: String) -> Unit,
    onHintImageClicked: (hintId: String) -> Unit,
    onHintImageRetried: (hintId: String) -> Unit,
    onLeaveClicked: () -> Unit,
    onDeleteClicked: () -> Unit,
) {
    val game = state.game
    val end = game.end

    EndHero(result = end?.result, isRevealed = uiState.hasEndedWhileOpen, isPlayer = !game.isMaster)

    Spacer(modifier = Modifier.height(ESTheme.spacing.l))

    uiState.epilogue?.let { epilogue ->
        EpilogueCard(epilogue = epilogue, character = game.character, isRevealed = uiState.hasEndedWhileOpen)

        Spacer(modifier = Modifier.height(ESTheme.spacing.l))
    }

    if (end != null) {
        ESCard(
            modifier = Modifier.fillMaxWidth(),
            style = ESCardDefaults.Style.STANDARD,
        ) {
            RecapRow(label = stringResource(Res.string.play_recap_played), value = timerText(duration = end.played))
            if (game.timer.addedMinutes > 0) {
                ESDivider()
                RecapRow(label = stringResource(Res.string.play_recap_added), value = durationText(minutes = game.timer.addedMinutes))
            }
            uiState.recap?.let { recap -> RecapFigures(recap = recap) }
        }

        Spacer(modifier = Modifier.height(ESTheme.spacing.l))

        uiState.recap?.takeIf { recap -> recap.missions.isNotEmpty() }?.let { recap ->
            MissionsRecap(missions = recap.missions)

            Spacer(modifier = Modifier.height(ESTheme.spacing.l))
        }
    }

    game.intro?.let {
        IntroCard(onClick = onReadIntroClicked)

        Spacer(modifier = Modifier.height(ESTheme.spacing.s))
    }

    ChatCard(uiState = uiState, game = game, onClick = onChatClicked)

    if (game.isMaster) {
        Spacer(modifier = Modifier.height(ESTheme.spacing.s))

        JournalCard(uiState = uiState, onClick = onJournalClicked)
    }

    Spacer(modifier = Modifier.height(ESTheme.spacing.l))

    // The hints sent stay to read; none is sent any more
    if (!uiState.hints.isNullOrEmpty()) {
        HintsSection(
            hints = uiState.hints,
            isMaster = game.isMaster,
            canSend = false,
            deletingHintId = uiState.actionHintId,
            hintImages = uiState.hintImages,
            failedHintImageIds = uiState.failedHintImageIds,
            hintLimit = game.hintLimit,
            sentHintCount = game.sentHintCount,
            character = game.character,
            onSendHintClicked = {},
            onDeleteHintClicked = onDeleteHintClicked,
            onHintImageClicked = onHintImageClicked,
            onHintImageRetried = onHintImageRetried,
        )

        Spacer(modifier = Modifier.height(ESTheme.spacing.l))
    }

    GameMembers(master = game.master, players = state.players, noPlayersText = null)

    Spacer(modifier = Modifier.height(ESTheme.spacing.xl))

    ESButton(
        modifier = Modifier.fillMaxWidth(),
        text = stringResource(Res.string.action_back_to_home),
        onClick = onHomeClicked,
        style = ESButtonDefaults.Style.PRIMARY,
        size = ESButtonDefaults.Size.LARGE,
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.m))

    // A finished game stays in the history of each member, who takes it out of theirs only (ADR-0008):
    // the server does it for the game master as for a player
    ESButton(
        modifier = Modifier.fillMaxWidth(),
        text = stringResource(Res.string.action_remove_from_history),
        onClick = if (game.isMaster) onDeleteClicked else onLeaveClicked,
        style = ESButtonDefaults.Style.DESTRUCTIVE_TEXT,
        size = ESButtonDefaults.Size.MEDIUM,
        isLoading = uiState.action == PlayAction.DELETE || uiState.action == PlayAction.LEAVE,
    )
}

/**
 * How a game ended, at the top of its recap: a large keyhole, its title and a word. Won, the keyhole
 * is open: amber, in the glow of its light. Lost or out of time, it stays shut, in the color of an
 * error. Ended while the player looked ([isRevealed]), once per game: a victory opens the keyhole, which
 * turns amber with a jolt while its light spreads in rings; a defeat only fades it in. The words rise
 * beside it from the start, so the result reads before the moment ends, and the phone of a player
 * tells it. Opened on a game already over, or less motion asked, it shows at rest, which tells the same.
 */
@Composable
private fun EndHero(result: GameResult?, isRevealed: Boolean, isPlayer: Boolean) {
    // Played once, through a rotation: the recap below stays to read
    var hasRevealed by rememberSaveable { mutableStateOf(false) }
    val isAnimated = isRevealed && !hasRevealed && !isReduceMotionRequested()
    val isWon = result == GameResult.WON
    val appearing = remember { Animatable(if (isAnimated) 0f else 1f) }
    // The light through the keyhole of a victory, from shut (0) to open (1)
    val light = remember { Animatable(if (isAnimated) 0f else 1f) }
    val jolt = remember { Animatable(1f) }
    val words = remember { Animatable(if (isAnimated) 0f else 1f) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        val isTold = isRevealed && !hasRevealed && isPlayer
        hasRevealed = hasRevealed || isRevealed
        launch {
            words.animateTo(targetValue = 1f, animationSpec = tween(durationMillis = END_WORDS_MS, delayMillis = END_WORDS_DELAY_MS))
        }
        if (isTold && !isWon) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        appearing.animateTo(targetValue = 1f, animationSpec = tween(durationMillis = END_APPEAR_MS))
        if (!isWon) return@LaunchedEffect
        // The lock gives way, the moment the phone of a player tells
        if (isTold) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        if (light.value < 1f) {
            launch {
                jolt.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                    initialVelocity = END_JOLT_VELOCITY,
                )
            }
        }
        light.animateTo(targetValue = 1f, animationSpec = tween(durationMillis = END_LIGHT_MS, easing = LinearEasing))
    }
    val shut = when (result) {
        GameResult.WON -> ESTheme.colors.outline
        GameResult.TIME_UP, GameResult.LOST -> ESTheme.colors.error
        // A game ended before the game master chose its end
        null -> ESTheme.colors.textSecondary
    }
    val open = ESTheme.colors.primary
    val rise = with(LocalDensity.current) { ESTheme.spacing.l.toPx() }

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // A decoration: the title says how the game ended
        Box(
            modifier = Modifier
                .size(END_KEYHOLE_SIZE)
                .graphicsLayer {
                    val scale = (END_KEYHOLE_START_SCALE + (1f - END_KEYHOLE_START_SCALE) * appearing.value) * jolt.value
                    scaleX = scale
                    scaleY = scale
                    alpha = appearing.value
                }
                .then(if (isWon) Modifier.drawBehind { drawKeyholeLight(progress = light.value, color = open) } else Modifier),
        ) {
            Image(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = if (isWon) 1f - lightShare(progress = light.value, share = END_AMBER_SHARE) else 1f },
                painter = painterResource(Res.drawable.logo_keyhole),
                contentDescription = null,
                colorFilter = ColorFilter.tint(shut),
            )

            if (isWon) {
                Image(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = lightShare(progress = light.value, share = END_AMBER_SHARE) },
                    painter = painterResource(Res.drawable.logo_keyhole),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(open),
                )
            }
        }

        Spacer(modifier = Modifier.height(ESTheme.spacing.m))

        Column(
            modifier = Modifier.graphicsLayer {
                alpha = words.value
                translationY = rise * (1f - words.value)
            },
        ) {
            ESText(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
                text = stringResource(
                    when (result) {
                        GameResult.WON -> Res.string.play_won_title
                        GameResult.TIME_UP -> Res.string.play_time_up_title
                        GameResult.LOST -> Res.string.play_lost_title
                        null -> Res.string.play_ended_title
                    },
                ),
                style = ESTheme.typography.headline,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(ESTheme.spacing.xs))

            ESText(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(
                    when (result) {
                        GameResult.WON -> Res.string.play_won_message
                        GameResult.TIME_UP -> Res.string.play_time_up_message
                        GameResult.LOST, null -> Res.string.play_ended_by_master
                    },
                ),
                style = ESTheme.typography.body,
                color = ESTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * The epilogue of the scenario, under the end: signed by its character when it has one, and typed
 * letter by letter once, when the game ended while the screen was open.
 */
@Composable
private fun EpilogueCard(epilogue: String, character: StoryCharacter?, isRevealed: Boolean) {
    var hasTyped by rememberSaveable { mutableStateOf(false) }
    ESCard(modifier = Modifier.fillMaxWidth(), style = ESCardDefaults.Style.STANDARD) {
        Column(modifier = Modifier.padding(ESTheme.spacing.m)) {
            if (character != null) {
                CharacterSignature(character = character)

                Spacer(modifier = Modifier.height(ESTheme.spacing.s))
            }

            TypedText(
                text = epilogue,
                isTyping = isRevealed && !hasTyped && !isReduceMotionRequested(),
                style = ESTheme.typography.body,
                onTyped = { hasTyped = true },
            )
        }
    }
}

/**
 * The light of an open keyhole, drawn from its glyph, at [progress] of its opening: a glow that stays,
 * and rings that spread and fade out, gone at rest.
 */
private fun DrawScope.drawKeyholeLight(progress: Float, color: Color) {
    val outer = size.minDimension / 2
    val glow = lightShare(progress = progress, share = END_GLOW_SHARE)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = END_GLOW_ALPHA * glow), Color.Transparent),
            center = center,
            radius = outer,
        ),
        radius = outer,
    )
    val ringWidth = END_RING_WIDTH.toPx()
    val inner = size.minDimension * END_GLYPH_SHARE / 2
    repeat(END_RING_COUNT) { index ->
        val ring = ((progress - index * END_RING_GAP) / (1f - (END_RING_COUNT - 1) * END_RING_GAP)).coerceIn(0f, 1f)
        if (ring <= 0f || ring >= 1f) return@repeat
        drawCircle(
            color = color.copy(alpha = END_RING_ALPHA * (1f - ring)),
            radius = inner + (outer - ringWidth - inner) * LinearOutSlowInEasing.transform(ring),
            style = Stroke(width = ringWidth),
        )
    }
}

/** How far a part of the opening that takes its first [share] has gone, at [progress] of the whole. */
private fun lightShare(progress: Float, share: Float): Float = FastOutSlowInEasing.transform((progress / share).coerceIn(0f, 1f))

private val END_KEYHOLE_SIZE = 140.dp

// The glyph of the keyhole takes this share of the height of its drawable, around its center
private const val END_GLYPH_SHARE = 0.38f

// The keyhole fades in from a little smaller, then a victory opens it: the color turns amber in the
// first part of the light, the glow comes in its first half and stays, the rings spread over all of it
private const val END_KEYHOLE_START_SCALE = 0.8f
private const val END_APPEAR_MS = 300
private const val END_LIGHT_MS = 1100
private const val END_AMBER_SHARE = 0.3f
private const val END_GLOW_SHARE = 0.5f
private const val END_GLOW_ALPHA = 0.3f
private const val END_RING_COUNT = 2
private const val END_RING_GAP = 0.2f
private const val END_RING_ALPHA = 0.6f
private val END_RING_WIDTH = 2.dp

// The push of a lock giving way, given to the keyhole at rest: the bouncy spring of a lock that opens
// brings it back, slow enough to be seen, after swelling it by about an eighth
private const val END_JOLT_VELOCITY = 3f

// The words rise with the keyhole, a beat after it: the result is read before the light ends
private const val END_WORDS_DELAY_MS = 150
private const val END_WORDS_MS = 400

/** The latest message of the chat, which opens it. */
@Composable
private fun ChatCard(uiState: PlayUIState, game: Game, onClick: () -> Unit) {
    val lastMessage = uiState.lastMessage
    val isMaster = game.isMaster
    val masterId = game.master.userId
    val character = game.character
    ESCard(
        modifier = Modifier.fillMaxWidth(),
        style = ESCardDefaults.Style.STANDARD,
    ) {
        ESRow(
            label = stringResource(Res.string.chat_title),
            supportingText = when {
                lastMessage != null -> stringResource(
                    Res.string.chat_preview_message,
                    lastMessage.shownAuthor(masterId = masterId, character = character)
                        .let { author -> if (author.isCharacter) author.username else memberName(username = author.username) },
                    lastMessage.text,
                )
                uiState.hasReadChat -> stringResource(
                    if (isMaster) Res.string.chat_preview_empty_master else Res.string.chat_preview_empty,
                )
                else -> null
            },
            onClick = onClick,
            style = ESRowDefaults.Style.STANDARD,
            // The messages of the others arrived since the game screen opened, not read yet
            badge = uiState.unreadMessages.takeIf { count -> count > 0 }?.let { count ->
                if (count > UNREAD_MESSAGES_SHOWN_MAX) "$UNREAD_MESSAGES_SHOWN_MAX+" else count.toString()
            },
            badgeContentDescription = pluralStringResource(Res.plurals.chat_unread, uiState.unreadMessages, uiState.unreadMessages),
        )
    }
}

// Beyond, the badge says "9+": how many exactly matters less than that there are some
private const val UNREAD_MESSAGES_SHOWN_MAX = 9

/** The intro of the game, read again: every member may. */
@Composable
private fun IntroCard(onClick: () -> Unit) {
    ESCard(
        modifier = Modifier.fillMaxWidth(),
        style = ESCardDefaults.Style.STANDARD,
    ) {
        ESRow(
            label = stringResource(Res.string.action_read_intro),
            onClick = onClick,
            style = ESRowDefaults.Style.STANDARD,
        )
    }
}

/** The latest entry of the journal, which opens it: for the game master only. */
@Composable
private fun JournalCard(uiState: PlayUIState, onClick: () -> Unit) {
    val lastEntry = uiState.lastJournalEntry
    ESCard(
        modifier = Modifier.fillMaxWidth(),
        style = ESCardDefaults.Style.STANDARD,
    ) {
        ESRow(
            label = stringResource(Res.string.journal_title),
            supportingText = when {
                lastEntry != null -> journalEntryText(entry = lastEntry)
                uiState.hasReadJournal -> stringResource(Res.string.journal_preview_empty)
                else -> null
            },
            onClick = onClick,
            style = ESRowDefaults.Style.STANDARD,
        )
    }
}

/** The figures of a game over, under its time: what a figure could not count is left out. */
@Composable
private fun RecapFigures(recap: GameRecap) {
    ESDivider()
    RecapRow(label = stringResource(Res.string.play_recap_missions_solved), value = recap.solvedMissionCount.toString())
    ESDivider()
    RecapRow(label = stringResource(Res.string.play_recap_hints), value = recap.hintCount.toString())
    recap.messageCount?.let { messageCount ->
        ESDivider()
        RecapRow(label = stringResource(Res.string.play_recap_messages), value = messageCount.toString())
    }
    recap.wrongAnswerCount?.let { wrongAnswerCount ->
        ESDivider()
        RecapRow(label = stringResource(Res.string.play_recap_wrong_answers), value = wrongAnswerCount.toString())
    }
}

/** The missions the players saw, in the order they unlocked: the time each took, its wrong answers. */
@Composable
private fun MissionsRecap(missions: List<MissionRecap>) {
    ESText(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { heading() },
        text = stringResource(Res.string.play_recap_by_mission),
        style = ESTheme.typography.subtitle,
    )

    Spacer(modifier = Modifier.height(ESTheme.spacing.xs))

    ESCard(
        modifier = Modifier.fillMaxWidth(),
        style = ESCardDefaults.Style.STANDARD,
    ) {
        missions.forEachIndexed { index, mission ->
            if (index > 0) ESDivider()
            val time = mission.time
            RecapRow(
                label = mission.title,
                detail = mission.wrongAnswerCount?.takeIf { count -> count > 0 }?.let { count ->
                    pluralStringResource(Res.plurals.play_recap_mission_wrong_answers, count, count)
                },
                value = when {
                    mission.isClosed -> stringResource(Res.string.play_recap_mission_closed)
                    !mission.isSolved -> stringResource(Res.string.play_recap_mission_unsolved)
                    time != null -> timerText(duration = time)
                    // Solved, unlocked before the recap existed: no time to tell
                    else -> "–"
                },
                isValueMuted = !mission.isSolved,
            )
        }
    }
}

@Composable
private fun RecapRow(label: String, value: String, detail: String? = null, isValueMuted: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(ESTheme.spacing.m)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            ESText(
                text = label,
                style = ESTheme.typography.body,
            )
            detail?.let {
                ESText(
                    text = detail,
                    style = ESTheme.typography.caption,
                    color = ESTheme.colors.textSecondary,
                )
            }
        }

        Spacer(modifier = Modifier.width(ESTheme.spacing.s))

        ESText(
            text = value,
            style = ESTheme.typography.subtitle,
            color = if (isValueMuted) ESTheme.colors.textSecondary else ESTheme.colors.primary,
        )
    }
}

@Composable
private fun PlayDialogs(
    uiState: PlayUIState,
    playerToKick: GameMember?,
    minutesToAdd: Int?,
    isEndDialogShown: Boolean,
    // How the game master chose to end the game, null until chosen: true for a victory
    isEndWon: Boolean?,
    isLeaveDialogShown: Boolean,
    isDeleteDialogShown: Boolean,
    onMinutesToAddChanged: (Int) -> Unit,
    onAddTimeDismissed: () -> Unit,
    onAddTimeConfirmed: () -> Unit,
    onEndResultChosen: (isWon: Boolean) -> Unit,
    onEndDismissed: () -> Unit,
    onEndConfirmed: () -> Unit,
    onKickDismissed: () -> Unit,
    onKickConfirmed: () -> Unit,
    onLeaveDismissed: () -> Unit,
    onLeaveConfirmed: () -> Unit,
    onDeleteDismissed: () -> Unit,
    onDeleteConfirmed: () -> Unit,
) {
    if (minutesToAdd != null) {
        val addedMinutes = (uiState.state as? GameState.Available)?.game?.timer?.addedMinutes ?: 0
        val choices = ADDED_MINUTES_CHOICES.filter { minutes -> addedMinutes + minutes <= ADDED_MINUTES_TOTAL_MAX }
        val index = choices.indexOf(minutesToAdd)
        ESDialog(
            title = stringResource(Res.string.action_add_time),
            message = stringResource(Res.string.add_time_dialog_message),
            confirmText = stringResource(Res.string.action_add),
            onConfirm = onAddTimeConfirmed,
            dismissText = stringResource(Res.string.action_cancel),
            onDismiss = onAddTimeDismissed,
            style = ESDialogDefaults.Style.STANDARD,
            isConfirmLoading = uiState.action == PlayAction.ADD_TIME,
        ) {
            ESStepper(
                label = stringResource(Res.string.add_time_minutes),
                value = durationText(minutes = minutesToAdd),
                onDecrease = { choices.getOrNull(index - 1)?.let(onMinutesToAddChanged) },
                onIncrease = { choices.getOrNull(index + 1)?.let(onMinutesToAddChanged) },
                decreaseContentDescription = stringResource(Res.string.add_time_fewer),
                increaseContentDescription = stringResource(Res.string.add_time_more),
                style = ESStepperDefaults.Style.STANDARD,
                size = ESStepperDefaults.Size.MEDIUM,
                isDecreaseEnabled = index > 0,
                isIncreaseEnabled = index in 0 until choices.lastIndex,
            )
        }
    }

    if (isEndDialogShown) {
        ESDialog(
            title = stringResource(Res.string.end_game_dialog_title),
            message = stringResource(Res.string.end_game_dialog_message),
            confirmText = stringResource(Res.string.action_end_game),
            onConfirm = onEndConfirmed,
            dismissText = stringResource(Res.string.action_keep_playing),
            onDismiss = onEndDismissed,
            style = ESDialogDefaults.Style.DESTRUCTIVE,
            isConfirmLoading = uiState.action == PlayAction.END,
        ) {
            Column(modifier = Modifier.selectableGroup()) {
                ESChoiceRow(
                    label = stringResource(Res.string.end_game_victory),
                    supportingText = stringResource(Res.string.end_game_victory_supporting),
                    isSelected = isEndWon == true,
                    onClick = { onEndResultChosen(true) },
                    kind = ESChoiceRowDefaults.Kind.SINGLE,
                    isEnabled = uiState.action != PlayAction.END,
                )
                ESChoiceRow(
                    label = stringResource(Res.string.end_game_defeat),
                    supportingText = stringResource(Res.string.end_game_defeat_supporting),
                    isSelected = isEndWon == false,
                    onClick = { onEndResultChosen(false) },
                    kind = ESChoiceRowDefaults.Kind.SINGLE,
                    isEnabled = uiState.action != PlayAction.END,
                )
            }

            // The game master says how it ends, nothing is chosen for them: confirmed without a
            // choice, they are reminded here, in the dialog
            if (uiState.isEndResultMissing) {
                ESText(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = ESTheme.spacing.xs)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    text = stringResource(Res.string.end_game_result_missing),
                    style = ESTheme.typography.bodySmall,
                    color = ESTheme.colors.error,
                )
            }
        }
    }

    if (playerToKick != null) {
        ESDialog(
            title = stringResource(Res.string.kick_player_dialog_title, playerToKick.username),
            message = stringResource(Res.string.kick_player_dialog_message, playerToKick.username),
            confirmText = stringResource(Res.string.action_kick),
            onConfirm = onKickConfirmed,
            dismissText = stringResource(Res.string.action_cancel),
            onDismiss = onKickDismissed,
            style = ESDialogDefaults.Style.DESTRUCTIVE,
            isConfirmLoading = uiState.action == PlayAction.KICK,
        )
    }

    val isOver = (uiState.state as? GameState.Available)?.game?.status == GameStatus.FINISHED
    if (isOver && (isLeaveDialogShown || isDeleteDialogShown)) {
        ESDialog(
            title = stringResource(Res.string.remove_from_history_dialog_title),
            message = stringResource(Res.string.remove_from_history_dialog_message),
            confirmText = stringResource(Res.string.action_remove),
            onConfirm = if (isDeleteDialogShown) onDeleteConfirmed else onLeaveConfirmed,
            dismissText = stringResource(Res.string.action_cancel),
            onDismiss = if (isDeleteDialogShown) onDeleteDismissed else onLeaveDismissed,
            style = ESDialogDefaults.Style.DESTRUCTIVE,
            isConfirmLoading = uiState.action == PlayAction.DELETE || uiState.action == PlayAction.LEAVE,
        )
    } else if (isLeaveDialogShown) {
        ESDialog(
            title = stringResource(Res.string.leave_game_dialog_title),
            message = stringResource(Res.string.leave_game_dialog_message),
            confirmText = stringResource(Res.string.action_leave),
            onConfirm = onLeaveConfirmed,
            dismissText = stringResource(Res.string.action_cancel),
            onDismiss = onLeaveDismissed,
            style = ESDialogDefaults.Style.STANDARD,
            isConfirmLoading = uiState.action == PlayAction.LEAVE,
        )
    }
}

private val previewMaster = GameMember(userId = "master", username = "Maître", avatarId = 3, isCurrentUser = true)

private val previewPlayers = listOf(
    GameMember(userId = "a", username = "Joueuse", avatarId = 8, isCurrentUser = false),
    GameMember(userId = "b", username = "Énigme", avatarId = 12, isCurrentUser = false),
)

private val previewGame = Game(
    id = "manor",
    title = "Le manoir",
    durationMinutes = 60,
    maxPlayers = null,
    master = previewMaster,
    playerCount = 2,
    joinCode = "ABC234",
    status = GameStatus.RUNNING,
    timer = GameTimer(endsAt = Instant.fromEpochMilliseconds(0), remaining = null, addedMinutes = 0),
    end = null,
    intro = null,
)

@Composable
private fun PreviewPlayScreen(uiState: PlayUIState) {
    ESTheme {
        PlayScreen(
            uiState = uiState,
            playerToKick = null,
            minutesToAdd = null,
            isEndDialogShown = false,
            isEndWon = null,
            isLeaveDialogShown = false,
            isDeleteDialogShown = false,
            missionToValidate = null,
            answerDrafts = emptyMap(),
            wrongAnswer = null,
            hintsBringIntoViewRequester = remember { BringIntoViewRequester() },
            snackbarState = rememberESSnackbarState(),
            onBackClicked = {},
            onHomeClicked = {},
            onChatClicked = {},
            onJournalClicked = {},
            onScanClicked = {},
            onSoundToggled = {},
            hintDraft = null,
            hintToDelete = null,
            hintToCancelTrigger = null,
            onSendHintClicked = {},
            onHintDraftChanged = {},
            onSendHintDismissed = {},
            onSendHintConfirmed = {},
            onDeleteHintClicked = {},
            onDeleteHintDismissed = {},
            onDeleteHintConfirmed = {},
            canTakePhoto = true,
            hintImageError = null,
            hintImageToView = null,
            isIntroShown = false,
            onReadIntroClicked = {},
            onIntroDismissed = {},
            onPickImageClicked = {},
            onTakePhotoClicked = {},
            onHintImageRemoved = {},
            onHintImageClicked = {},
            onHintImageRetried = {},
            onHintImageDismissed = {},
            onPreparedHintSendClicked = {},
            onHintTyped = {},
            onCancelHintTriggerClicked = {},
            onCancelHintTriggerDismissed = {},
            onCancelHintTriggerConfirmed = {},
            onAnswerChanged = { _, _ -> },
            onAnswerSubmitted = { _, _ -> },
            onAddMissionClicked = {},
            onMissionClicked = {},
            onUnlockClicked = {},
            onValidateClicked = {},
            onValidateDismissed = {},
            onValidateConfirmed = {},
            onPauseClicked = {},
            onResumeClicked = {},
            onAddTimeClicked = {},
            onMinutesToAddChanged = {},
            onAddTimeDismissed = {},
            onAddTimeConfirmed = {},
            onEndClicked = {},
            onEndResultChosen = {},
            onEndDismissed = {},
            onEndConfirmed = {},
            onKickClicked = {},
            onKickDismissed = {},
            onKickConfirmed = {},
            onLeaveClicked = {},
            onLeaveDismissed = {},
            onLeaveConfirmed = {},
            onDeleteClicked = {},
            onDeleteDismissed = {},
            onDeleteConfirmed = {},
        )
    }
}

@Preview
@Composable
private fun PreviewPlayScreenForTheMaster() {
    PreviewPlayScreen(
        uiState = PlayUIState(
            state = GameState.Available(game = previewGame, players = previewPlayers),
            remaining = 42.minutes + 7.seconds,
        ),
    )
}

@Preview
@Composable
private fun PreviewPlayScreenPausedForAPlayer() {
    PreviewPlayScreen(
        uiState = PlayUIState(
            state = GameState.Available(
                game = previewGame.copy(
                    master = previewMaster.copy(isCurrentUser = false),
                    status = GameStatus.PAUSED,
                ),
                players = previewPlayers,
            ),
            remaining = 1.minutes + 30.seconds,
        ),
    )
}

@Preview
@Composable
private fun PreviewPlayScreenOver() {
    PreviewPlayScreen(
        uiState = PlayUIState(
            state = GameState.Available(
                game = previewGame.copy(
                    status = GameStatus.FINISHED,
                    timer = GameTimer(endsAt = null, remaining = null, addedMinutes = 10),
                    end = GameEnd(result = GameResult.TIME_UP, played = 70.minutes),
                ),
                players = previewPlayers,
            ),
        ),
    )
}

@Preview
@Composable
private fun PreviewPlayScreenWon() {
    PreviewPlayScreen(
        uiState = PlayUIState(
            state = GameState.Available(
                game = previewGame.copy(
                    status = GameStatus.FINISHED,
                    timer = GameTimer(endsAt = null, remaining = null, addedMinutes = 0),
                    end = GameEnd(result = GameResult.WON, played = 52.minutes),
                ),
                players = previewPlayers,
            ),
        ),
    )
}
