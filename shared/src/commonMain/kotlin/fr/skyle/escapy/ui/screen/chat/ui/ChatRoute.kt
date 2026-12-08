package fr.skyle.escapy.ui.screen.chat.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.skyle.escapy.designsystem.core.snackbar.rememberESSnackbarState
import fr.skyle.escapy.ui.core.error.gameErrorMessages
import fr.skyle.escapy.ui.core.event.ObserveEvents
import fr.skyle.escapy.ui.screen.chat.ui.ChatViewModel.ChatEvent
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ChatRoute(
    gameId: String,
    navigateBack: () -> Unit,
    viewModel: ChatViewModel = koinViewModel(key = gameId) { parametersOf(gameId) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var draft by rememberSaveable { mutableStateOf("") }
    var newMissionTitle by rememberSaveable { mutableStateOf<String?>(null) }
    val hapticFeedback = LocalHapticFeedback.current
    val snackbarState = rememberESSnackbarState()
    val errorMessages = gameErrorMessages()

    ObserveEvents(viewModel.event) { event ->
        when (event) {
            is ChatEvent.SendFailed -> {
                // The text comes back, unless the user started another message meanwhile
                if (draft.isEmpty()) draft = event.text
                snackbarState.show(message = errorMessages.getValue(event.error))
            }

            is ChatEvent.MissionUnlocked -> {
                newMissionTitle = event.title
                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
            }
        }
    }

    // Told for a while, then gone: the missions wait on the game screen
    LaunchedEffect(newMissionTitle) {
        if (newMissionTitle != null) {
            delay(NEW_MISSION_SHOWN)
            newMissionTitle = null
        }
    }

    ChatScreen(
        uiState = uiState,
        draft = draft,
        newMissionTitle = newMissionTitle,
        snackbarState = snackbarState,
        onBackClicked = navigateBack,
        onSeeMissionClicked = navigateBack,
        onDraftChanged = { text -> draft = text },
        onPresetClicked = { text -> viewModel.onSendClicked(text = text) },
        onSendClicked = {
            viewModel.onSendClicked(text = draft)
            draft = ""
        },
    )
}

private val NEW_MISSION_SHOWN = 10.seconds
