package fr.skyle.escapy.ui.screen.play.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import fr.skyle.escapy.domain.model.ChatMessage
import fr.skyle.escapy.domain.model.Game
import fr.skyle.escapy.domain.model.GameRecap
import fr.skyle.escapy.domain.model.GameResult
import fr.skyle.escapy.domain.model.GameState
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.domain.model.Hint
import fr.skyle.escapy.domain.model.JournalEntry
import fr.skyle.escapy.domain.model.Mission
import fr.skyle.escapy.domain.model.MissionState
import fr.skyle.escapy.domain.model.PreparedHint
import fr.skyle.escapy.domain.model.QrScan
import fr.skyle.escapy.domain.model.QrScanResult
import fr.skyle.escapy.domain.usecase.chat.CountMessagesUseCase
import fr.skyle.escapy.domain.usecase.chat.WatchMessagesUseCase
import fr.skyle.escapy.domain.usecase.clock.EstimateServerClockOffsetUseCase
import fr.skyle.escapy.domain.usecase.game.AddTimeUseCase
import fr.skyle.escapy.domain.usecase.game.CancelGameUseCase
import fr.skyle.escapy.domain.usecase.game.EndGameUseCase
import fr.skyle.escapy.domain.usecase.game.ExpireGameUseCase
import fr.skyle.escapy.domain.usecase.game.GetEpilogueUseCase
import fr.skyle.escapy.domain.usecase.game.KickPlayerUseCase
import fr.skyle.escapy.domain.usecase.game.LeaveGameUseCase
import fr.skyle.escapy.domain.usecase.game.PauseGameUseCase
import fr.skyle.escapy.domain.usecase.game.ResumeGameUseCase
import fr.skyle.escapy.domain.usecase.game.WatchGameUseCase
import fr.skyle.escapy.domain.usecase.hint.CancelHintTriggerUseCase
import fr.skyle.escapy.domain.usecase.hint.DeleteHintUseCase
import fr.skyle.escapy.domain.usecase.hint.LoadHintImageUseCase
import fr.skyle.escapy.domain.usecase.hint.SendDueHintsUseCase
import fr.skyle.escapy.domain.usecase.hint.SendHintUseCase
import fr.skyle.escapy.domain.usecase.hint.SendImageHintUseCase
import fr.skyle.escapy.domain.usecase.hint.SendPreparedHintUseCase
import fr.skyle.escapy.domain.usecase.hint.WatchHintsUseCase
import fr.skyle.escapy.domain.usecase.hint.WatchPreparedHintsUseCase
import fr.skyle.escapy.domain.usecase.journal.WatchJournalUseCase
import fr.skyle.escapy.domain.usecase.mission.SubmitAnswerUseCase
import fr.skyle.escapy.domain.usecase.mission.UnlockMissionUseCase
import fr.skyle.escapy.domain.usecase.mission.ValidateMissionUseCase
import fr.skyle.escapy.domain.usecase.mission.WatchMissionsUseCase
import fr.skyle.escapy.domain.validation.HintRules
import fr.skyle.escapy.platform.alert.GameAlert
import fr.skyle.escapy.platform.sound.SoundPlayer
import fr.skyle.escapy.platform.sound.SoundSettings
import fr.skyle.escapy.ui.core.error.GameError
import fr.skyle.escapy.ui.core.error.toGameError
import fr.skyle.escapy.ui.core.mission.ScannedMissions
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * A started game, live, then its recap. The timer shows the time left by the clock of the server,
 * which the device estimates (see docs/Common/02_CONVENTIONS.md): it is computed again from the
 * clock at each tick, never counted down by itself. When it reaches zero, the app asks the server to
 * record it; the server decides by its own clock.
 *
 * The game master pauses, resumes, adds time, ends the game, excludes a player and deletes the
 * game once over; a player leaves it. The latest message of the chat shows, to open it. The
 * players answer the missions here, under the timer; the game master unlocks and validates them. The dialogs of the screen ask first: these actions run once
 * confirmed, pausing and resuming apart.
 */
class PlayViewModel(
    private val gameId: String,
    private val watchGameUseCase: WatchGameUseCase,
    private val watchMessagesUseCase: WatchMessagesUseCase,
    private val estimateServerClockOffsetUseCase: EstimateServerClockOffsetUseCase,
    private val pauseGameUseCase: PauseGameUseCase,
    private val resumeGameUseCase: ResumeGameUseCase,
    private val addTimeUseCase: AddTimeUseCase,
    private val endGameUseCase: EndGameUseCase,
    private val expireGameUseCase: ExpireGameUseCase,
    private val kickPlayerUseCase: KickPlayerUseCase,
    private val leaveGameUseCase: LeaveGameUseCase,
    private val cancelGameUseCase: CancelGameUseCase,
    private val watchMissionsUseCase: WatchMissionsUseCase,
    private val submitAnswerUseCase: SubmitAnswerUseCase,
    private val unlockMissionUseCase: UnlockMissionUseCase,
    private val validateMissionUseCase: ValidateMissionUseCase,
    private val watchJournalUseCase: WatchJournalUseCase,
    private val watchHintsUseCase: WatchHintsUseCase,
    private val sendHintUseCase: SendHintUseCase,
    private val deleteHintUseCase: DeleteHintUseCase,
    private val sendImageHintUseCase: SendImageHintUseCase,
    private val loadHintImageUseCase: LoadHintImageUseCase,
    private val watchPreparedHintsUseCase: WatchPreparedHintsUseCase,
    private val sendPreparedHintUseCase: SendPreparedHintUseCase,
    private val sendDueHintsUseCase: SendDueHintsUseCase,
    private val cancelHintTriggerUseCase: CancelHintTriggerUseCase,
    private val getEpilogueUseCase: GetEpilogueUseCase,
    private val countMessagesUseCase: CountMessagesUseCase,
    private val gameAlert: GameAlert,
    private val scannedMissions: ScannedMissions,
    soundPlayer: SoundPlayer,
    private val soundSettings: SoundSettings,
    private val clock: Clock,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlayUIState())
    val uiState: StateFlow<PlayUIState> = _uiState.asStateFlow()

    private val _event = Channel<PlayEvent>(Channel.BUFFERED)
    val event = _event.receiveAsFlow()

    private var watching: Job? = null
    private var watchingChat: Job? = null
    // The end whose epilogue is read, once the game is over
    private var epilogueResult: GameResult? = null

    // Whether the messages of the chat were counted, once the game is over, for its recap
    private var hasCountedMessages = false
    private var watchingMissions: Job? = null
    private var watchingJournal: Job? = null
    private var watchingHints: Job? = null
    private var watchingPreparedHints: Job? = null

    // The hints already seen, null until the first read: those of the first read are no news, and a
    // hint seen once never alerts again, even when the observation starts over
    private var seenHintIds: Set<String>? = null

    // The messages of the other members seen so far, the same way; and whether the chat is open over
    // the game screen, where they are read
    private var seenMessageIds: Set<String>? = null
    private var isChatOpen = false

    // The images of the hints being read, so that each is read once at a time
    private val loadingHintImageIds = mutableSetOf<String>()

    // Kept apart from the state: observing the state here would count as the screen observing it
    private val isRunning = MutableStateFlow(false)

    // The end of the timer while the game runs: a flow of its own, as the screen watching the state
    // counts as shown (see tick)
    private val runningEndsAt = MutableStateFlow<Instant?>(null)
    private var estimating: Job? = null

    // How far the clock of the server is ahead of the device: null until a first estimate
    private var clockOffset: Duration? = null

    // The call that asks the server to record the time up, and when its answer came, by the
    // estimated server time
    private var expiring: Job? = null
    private var lastExpiryAt: Instant? = null

    // The prepared hints whose time came, asked for as the time up is: never two calls at once, then a
    // few tries per hint and time, the estimated clock being maybe ahead of the server's. The planned
    // function of the server sends what these miss
    private var sendingDueHints: Job? = null
    private var lastDueHintsAt: Instant? = null
    private val dueHintTries = mutableMapOf<String, Int>()

    private var hasResumedOnce = false

    // The sounds of the game, for a player who did not mute them
    private val soundscape = GameSoundscape(player = soundPlayer, settings = soundSettings)

    init {
        watch()
        estimateClock()
        tick()
        expireWhileCovered()
        tellScans()
        viewModelScope.launch {
            soundSettings.isMuted.collect { isMuted -> _uiState.update { uiState -> uiState.copy(isSoundMuted = isMuted) } }
        }
    }

    /**
     * The screen opened at the launch of the game, once: a count of three seconds as soon as the game
     * is read, each with its sound, then the intro and its sound.
     */
    fun onLaunched() {
        if (hasCountedDown) return
        hasCountedDown = true
        viewModelScope.launch {
            _uiState.first { uiState -> uiState.state is GameState.Available }
            for (second in COUNTDOWN_SECONDS downTo 1) {
                _uiState.update { uiState -> uiState.copy(countdown = second) }
                soundscape.onCountdown()
                delay(1.seconds)
            }
            _uiState.update { uiState -> uiState.copy(countdown = null) }
            soundscape.onLaunched()
        }
    }

    // The count of the launch runs once, through a rotation or a return from the chat
    private var hasCountedDown = false

    /** Mutes the sounds of the game on this phone, or plays them again: one choice for every game. */
    fun onSoundToggled() = soundSettings.setMuted(!soundSettings.isMuted.value)

    private fun watch() {
        // The latest message of the chat, which the screen shows to open it
        watchingChat = viewModelScope.launch {
            watchMessagesUseCase(gameId = gameId)
                .catch { exception ->
                    Logger.e(throwable = exception) { "Failed to read the chat" }
                }
                .collect { messages ->
                    onMessagesRead(messages = messages)
                    _uiState.update { uiState ->
                        uiState.copy(lastMessage = messages.lastOrNull(), hasReadChat = true)
                    }
                }
        }
        watchingHints = viewModelScope.launch {
            watchHintsUseCase(gameId = gameId)
                .catch { exception ->
                    Logger.e(throwable = exception) { "Failed to read the hints" }
                }
                .collect { hints ->
                    _uiState.update { uiState ->
                        uiState.copy(hints = hints)
                    }
                    onHintsRead(ids = hints.map { hint -> hint.id }.toSet())
                    loadHintImages(images = hints.map { hint -> hint.id to hint.imagePath })
                }
        }
        watching = viewModelScope.launch {
            watchGameUseCase(gameId = gameId)
                .catch { exception ->
                    Logger.e(throwable = exception) { "Failed to read the game" }
                }
                .collect { state ->
                    _uiState.update { uiState ->
                        // Over while the screen was open, not when it opened on a game already over
                        val previous = (uiState.state as? GameState.Available)?.game?.status
                        val isOverNow = (state as? GameState.Available)?.game?.status == GameStatus.FINISHED
                        val endsNow = previous != null && previous != GameStatus.FINISHED && isOverNow
                        uiState.copy(state = state, hasEndedWhileOpen = uiState.hasEndedWhileOpen || endsNow)
                    }
                    (state as? GameState.Available)?.game?.let(soundscape::onGame)
                    isRunning.value = (state as? GameState.Available)?.game?.status == GameStatus.RUNNING
                    runningEndsAt.value = (state as? GameState.Available)?.game?.takeIf { game -> game.status == GameStatus.RUNNING }?.timer?.endsAt
                    refreshRemaining()
                    if (state is GameState.Available && watchingMissions == null) {
                        watchMissions(isMaster = state.game.isMaster)
                    }
                    (state as? GameState.Available)?.game?.end?.let { end ->
                        readEpilogue(result = end.result)
                        countMessages()
                    }
                }
        }
    }

    // Once the game is over: the chat is closed, its count is final
    private fun countMessages() {
        if (hasCountedMessages) return
        hasCountedMessages = true
        viewModelScope.launch {
            val messageCount = countMessagesUseCase(gameId = gameId)
            _uiState.update { uiState -> uiState.copy(messageCount = messageCount) }
        }
    }

    // Once the game is over, never before: the players may not read it until then
    private fun readEpilogue(result: GameResult) {
        if (epilogueResult == result) return
        epilogueResult = result
        viewModelScope.launch {
            val epilogue = getEpilogueUseCase(gameId = gameId, result = result)
            _uiState.update { uiState -> uiState.copy(epilogue = epilogue) }
        }
    }

    // Once the role is known: every mission for the game master, the unlocked ones for a player, whose
    // observation of the full missions would be refused, and delay the others on Android
    private fun watchMissions(isMaster: Boolean) {
        watchingMissions = viewModelScope.launch {
            watchMissionsUseCase(gameId = gameId, isMaster = isMaster)
                .catch { exception ->
                    Logger.e(throwable = exception) { "Failed to read the missions" }
                }
                .collect { missions ->
                    soundscape.onMissions(missions = missions)
                    _uiState.update { uiState ->
                        uiState.copy(missions = missions)
                    }
                }
        }
        if (isMaster) {
            watchJournal()
            watchPreparedHints()
        }
    }

    // The hints prepared in the scenario of the game, which the game master sends in one gesture: the
    // rules refuse them to the players
    private fun watchPreparedHints() {
        watchingPreparedHints = viewModelScope.launch {
            watchPreparedHintsUseCase(gameId = gameId)
                .catch { exception ->
                    Logger.e(throwable = exception) { "Failed to read the prepared hints" }
                }
                .collect { preparedHints ->
                    _uiState.update { uiState -> uiState.copy(preparedHints = preparedHints) }
                    loadHintImages(images = preparedHints.map { hint -> hint.id to hint.imagePath })
                }
        }
    }

    /** Sends a prepared hint to the players, in one gesture, for the game master. */
    /** Cancels for good the sending on its own of a prepared hint: it goes by hand only. */
    fun onHintTriggerCancelConfirmed(hintId: String) {
        runAction(action = PlayAction.CANCEL_HINT_TRIGGER, failureMessage = "Failed to cancel the sending of a hint", hintId = hintId) {
            cancelHintTriggerUseCase(gameId = gameId, hintId = hintId)
        }
    }

    /** A hint just arrived is typed: it shows whole from now on. */
    fun onHintTyped(hintId: String) = _uiState.update { uiState -> uiState.copy(typedHintIds = uiState.typedHintIds - hintId) }

    // At the limit of hints, told rather than sent: the server refuses it anyway
    fun onPreparedHintSendClicked(hintId: String) {
        if (availableGame()?.isHintLimitReached == true) {
            viewModelScope.launch {
                _event.send(PlayEvent.ShowError(error = GameError.HINT_LIMIT_REACHED))
            }
            return
        }
        runAction(action = PlayAction.SEND_PREPARED_HINT, failureMessage = "Failed to send a prepared hint", hintId = hintId) {
            sendPreparedHintUseCase(gameId = gameId, hintId = hintId)
        }
    }

    // The latest entry of the journal, which the game master's screen shows to open it: the rules
    // refuse the journal to the players
    private fun watchJournal() {
        watchingJournal = viewModelScope.launch {
            watchJournalUseCase(gameId = gameId)
                .catch { exception ->
                    Logger.e(throwable = exception) { "Failed to read the journal" }
                }
                .collect { entries ->
                    _uiState.update { uiState ->
                        uiState.copy(lastJournalEntry = entries.firstOrNull(), hasReadJournal = true)
                    }
                }
        }
    }

    // The messages of the other members that arrive while the game is open ring and wait to be read,
    // unless the chat is open, where they are read; those already there at the first read are read
    private fun onMessagesRead(messages: List<ChatMessage>) {
        val ids = messages.filterNot { message -> message.isMine }.map { message -> message.id }.toSet()
        val seen = seenMessageIds
        seenMessageIds = (seen ?: emptySet()) + ids
        if (seen == null) return
        val arrived = (ids - seen).size
        if (arrived == 0 || isChatOpen) return
        gameAlert.messageReceived()
        _uiState.update { uiState -> uiState.copy(unreadMessages = uiState.unreadMessages + arrived) }
    }

    /** The chat opens over the game screen: its messages are read there. */
    fun onChatOpened() {
        isChatOpen = true
        _uiState.update { uiState -> uiState.copy(unreadMessages = 0) }
    }

    /** The game screen shows again, the chat closed if it was open. */
    fun onShown() {
        if (isChatOpen) {
            isChatOpen = false
            _uiState.update { uiState -> uiState.copy(unreadMessages = 0) }
        }
    }

    // A player is told of the hints they had not seen yet, once however many arrive; the game master
    // sent them
    private suspend fun onHintsRead(ids: Set<String>) {
        val seen = seenHintIds
        seenHintIds = (seen ?: emptySet()) + ids
        if (seen == null || (ids - seen).isEmpty()) return
        if (availableGame()?.isMaster == false) {
            gameAlert.hintReceived()
            // Typed letter by letter, the hints just arrived
            _uiState.update { uiState -> uiState.copy(typedHintIds = uiState.typedHintIds + (ids - seen)) }
            _event.send(PlayEvent.HintReceived)
        }
    }

    // Each image is read once, then kept by the Repository; a failure waits for the user to retry. A
    // prepared hint keeps its id and its image once sent: one read serves both
    private fun loadHintImages(images: List<Pair<String, String?>>) {
        val uiState = _uiState.value
        images.forEach { (hintId, path) ->
            if (path == null) return@forEach
            if (hintId in uiState.hintImages || hintId in uiState.failedHintImageIds || !loadingHintImageIds.add(hintId)) return@forEach
            viewModelScope.launch {
                try {
                    val jpeg = loadHintImageUseCase(imagePath = path)
                    _uiState.update { current -> current.copy(hintImages = current.hintImages + (hintId to jpeg)) }
                } catch (exception: CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    Logger.w(throwable = exception) { "Failed to read the image of a hint" }
                    _uiState.update { current -> current.copy(failedHintImageIds = current.failedHintImageIds + hintId) }
                } finally {
                    loadingHintImageIds.remove(hintId)
                }
            }
        }
    }

    /** Reads again the image of a hint that failed. */
    fun onHintImageRetried(hintId: String) {
        _uiState.update { uiState -> uiState.copy(failedHintImageIds = uiState.failedHintImageIds - hintId) }
        val uiState = _uiState.value
        loadHintImages(
            images = uiState.hints.orEmpty().map { hint -> hint.id to hint.imagePath } +
                uiState.preparedHints.orEmpty().map { hint -> hint.id to hint.imagePath },
        )
    }

    /** The image the game master picked for the hint they write, as a JPEG. */
    /** The sheet of a hint opens empty: nothing picked for a hint before, sent or not, comes back. */
    /**
     * The game master asks to write a hint: at the limit of hints, they are told it; otherwise its sheet
     * opens, empty.
     */
    fun onSendHintClicked() {
        viewModelScope.launch {
            if (availableGame()?.isHintLimitReached == true) {
                _event.send(PlayEvent.ShowError(error = GameError.HINT_LIMIT_REACHED))
            } else {
                onHintSheetOpened()
                _event.send(PlayEvent.HintSheetOpened)
            }
        }
    }

    fun onHintSheetOpened() = _uiState.update { uiState -> uiState.copy(hintImage = null, hintTextError = null) }

    /** The text of the hint changed: its error no longer applies. */
    fun onHintDraftEdited() = _uiState.update { uiState -> uiState.copy(hintTextError = null) }

    // With or without an image, the rule of the text changes: its error no longer applies
    fun onHintImagePicked(jpeg: ByteArray) = _uiState.update { uiState -> uiState.copy(hintImage = jpeg, hintTextError = null) }

    fun onHintImageRemoved() = _uiState.update { uiState -> uiState.copy(hintImage = null, hintTextError = null) }

    /**
     * Sends a hint to the players, for the game master: the picked image with [text] as its caption,
     * or [text] alone. The dialog closes once it is sent.
     */
    fun onHintSendClicked(text: String) {
        if (_uiState.value.action != null) return
        val image = _uiState.value.hintImage
        // A text is needed alone, a caption may be empty: what breaks the rule is told under it
        if (if (image == null) !HintRules.isValidText(text) else !HintRules.isValidCaption(text)) {
            _uiState.update { uiState -> uiState.copy(hintTextError = GameError.INVALID_HINT) }
            return
        }
        runAction(action = PlayAction.SEND_HINT, failureMessage = "Failed to send a hint") {
            try {
                if (image == null) {
                    sendHintUseCase(gameId = gameId, text = text)
                } else {
                    sendImageHintUseCase(gameId = gameId, caption = text, jpeg = image).collect { progress ->
                        _uiState.update { uiState -> uiState.copy(hintUploadProgress = progress ?: 0f) }
                    }
                    _uiState.update { uiState -> uiState.copy(hintImage = null) }
                }

                _event.send(PlayEvent.HintSent)
            } finally {
                _uiState.update { uiState -> uiState.copy(hintUploadProgress = null) }
            }
        }
    }

    /** Removes a hint sent by mistake, for the game master. */
    fun onHintDeleteConfirmed(hintId: String) {
        runAction(action = PlayAction.DELETE_HINT, failureMessage = "Failed to remove a hint", hintId = hintId) {
            deleteHintUseCase(gameId = gameId, hintId = hintId)
        }
    }

    /** Sends [answer] to a mission; the server alone says whether it is right. An empty one is told. */
    fun onAnswerSubmitted(missionId: String, answer: String) {
        if (_uiState.value.answeringMissionId != null) return
        if (answer.isBlank()) {
            viewModelScope.launch {
                _event.send(PlayEvent.ShowError(error = GameError.MISSING_ANSWER))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { uiState ->
                uiState.copy(answeringMissionId = missionId)
            }
            try {
                val isCorrect = submitAnswerUseCase(gameId = gameId, missionId = missionId, answer = answer)

                _event.send(PlayEvent.AnswerChecked(missionId = missionId, isCorrect = isCorrect))
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { "Failed to send an answer" }

                _event.send(PlayEvent.ShowError(error = exception.toGameError()))
            } finally {
                _uiState.update { uiState ->
                    uiState.copy(answeringMissionId = null)
                }
            }
        }
    }

    fun onUnlockClicked(missionId: String) {
        runAction(action = PlayAction.UNLOCK, missionId = missionId, failureMessage = "Failed to unlock a mission") {
            unlockMissionUseCase(gameId = gameId, missionId = missionId)
        }
    }

    fun onValidateConfirmed(missionId: String) {
        runAction(action = PlayAction.VALIDATE, missionId = missionId, failureMessage = "Failed to validate a mission") {
            validateMissionUseCase(gameId = gameId, missionId = missionId)
        }
    }

    /** Estimates the clock offset again: the device slept, or its clock may have been set. */
    fun onResumed() {
        // The first resume is the screen showing up, which init already estimates for
        if (hasResumedOnce) {
            estimateClock()
        }
        hasResumedOnce = true
    }

    private fun estimateClock() {
        estimating?.cancel()
        estimating = viewModelScope.launch {
            try {
                estimateServerClockOffsetUseCase().collect { offset ->
                    clockOffset = offset
                    refreshRemaining()
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { "Failed to estimate the clock of the server" }

                // Without the server, the clock of the device is the best guess left
                if (clockOffset == null) {
                    clockOffset = Duration.ZERO
                    refreshRemaining()
                }
            }
        }
    }

    /**
     * Computes the time left again and again, while the timer runs and the screen shows it: the
     * screen stops observing in the background, and the timer is computed again when it comes back.
     */
    private fun tick() {
        viewModelScope.launch {
            combine(
                _uiState.subscriptionCount.map { count -> count > 0 },
                isRunning,
            ) { isShown, isRunning -> isShown && isRunning }
                .distinctUntilChanged()
                .collectLatest { isTicking ->
                    while (isTicking) {
                        refreshRemaining()
                        delay(TICK)
                    }
                }
        }
    }

    /**
     * Tells what a QR code just did, back from the scan, which closed as soon as it did something;
     * not a final mission that makes the victory, which comes with the game.
     */
    private fun tellScans() {
        viewModelScope.launch {
            scannedMissions.latest.collect { scanned ->
                if (scanned == null || scanned.gameId != gameId) return@collect
                scannedMissions.consume(scanned = scanned)
                if (!isWinning(scan = scanned.scan)) _event.send(PlayEvent.MissionScanned(scan = scanned.scan))
            }
        }
    }

    // Whether [scan] solved the last final mission the user sees, as the missions read so far say
    private fun isWinning(scan: QrScan): Boolean {
        if (scan.result != QrScanResult.SOLVED) return false
        val finals = _uiState.value.missions.orEmpty().filter { mission -> mission.isFinal }
        return finals.any { mission -> mission.id == scan.missionId } &&
            finals.all { mission -> mission.id == scan.missionId || mission.state == MissionState.SOLVED }
    }

    /**
     * Records the time up at the end of the timer even while another screen of the game covers this
     * one (the chat, the journal, the scan): the timer only ticks while shown, and the members there
     * would never see the end otherwise. A few tries only, the clock may be a little ahead: the
     * screen shown again ticks and asks on its own.
     */
    private fun expireWhileCovered() {
        viewModelScope.launch {
            runningEndsAt.collectLatest { endsAt ->
                if (endsAt == null) return@collectLatest
                repeat(COVERED_EXPIRY_TRIES) {
                    delay(endsAt - serverNow())
                    expire(serverNow = serverNow())
                    delay(EXPIRY_RETRY)
                }
            }
        }
    }

    // The device clock alone until the offset is estimated: the best guess left
    private fun serverNow(): Instant = clock.now() + (clockOffset ?: Duration.ZERO)

    private fun refreshRemaining() {
        val game = availableGame() ?: return
        val remaining = if (game.status == GameStatus.RUNNING) {
            val offset = clockOffset ?: return
            val serverNow = clock.now() + offset
            sendDueHints(game = game, serverNow = serverNow)
            game.remainingAt(serverNow).also { remaining ->
                if (remaining == Duration.ZERO) expire(serverNow = serverNow)
                soundscape.onRemaining(remaining = remaining)
            }
        } else {
            // Paused, waiting or over: the time left does not depend on the time
            game.remainingAt(clock.now())
        }
        _uiState.update { uiState ->
            uiState.copy(remaining = remaining.roundedUpToSeconds())
        }
    }

    // Asks the server to record the time up, again a little later while it says the game goes on:
    // the estimated clock may be slightly ahead of the server. Never while a call is under way: a
    // function waking up takes seconds, and calls piling up on one game slow each other down
    private fun expire(serverNow: Instant) {
        if (expiring?.isActive == true) return
        val lastExpiry = lastExpiryAt
        if (lastExpiry != null && serverNow - lastExpiry < EXPIRY_RETRY) return
        expiring = viewModelScope.launch {
            try {
                expireGameUseCase(gameId = gameId)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { "Failed to record the time up" }
            } finally {
                // The wait before trying again counts from the answer
                lastExpiryAt = clock.now() + (clockOffset ?: Duration.ZERO)
            }
        }
    }

    private fun sendDueHints(game: Game, serverNow: Instant) {
        if (!game.isMaster || sendingDueHints?.isActive == true) return
        val lastCall = lastDueHintsAt
        if (lastCall != null && serverNow - lastCall < DUE_HINTS_RETRY) return
        // Keyed by hint and time: added time moves a trigger before the end, which is tried again
        // Neither a hint cancelled nor one held back by its mission solved: the server would send none
        val solvedMissionIds = _uiState.value.solvedMissionIds
        val due = _uiState.value.preparedHints.orEmpty().mapNotNull { hint ->
            if (!HintRules.mayGoOnItsOwn(hint = hint, solvedMissionIds = solvedMissionIds)) return@mapNotNull null
            val dueAt = hint.trigger?.let { trigger -> HintRules.dueAt(trigger = trigger, game = game) } ?: return@mapNotNull null
            "${hint.id}@$dueAt".takeIf { key -> serverNow >= dueAt && (dueHintTries[key] ?: 0) < DUE_HINTS_TRIES }
        }
        if (due.isEmpty()) return
        due.forEach { key -> dueHintTries[key] = (dueHintTries[key] ?: 0) + 1 }
        sendingDueHints = viewModelScope.launch {
            try {
                sendDueHintsUseCase(gameId = gameId)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { "Failed to ask for the hints whose time came" }
            } finally {
                lastDueHintsAt = clock.now() + (clockOffset ?: Duration.ZERO)
            }
        }
    }

    fun onPauseClicked() {
        runAction(action = PlayAction.PAUSE, failureMessage = "Failed to pause the game") {
            pauseGameUseCase(gameId = gameId)
        }
    }

    fun onResumeClicked() {
        runAction(action = PlayAction.RESUME, failureMessage = "Failed to resume the game") {
            resumeGameUseCase(gameId = gameId)
        }
    }

    fun onAddTimeConfirmed(minutes: Int) {
        // The minutes added so far, as the user saw them: a call sent again adds nothing twice
        val addedMinutes = availableGame()?.timer?.addedMinutes ?: return
        runAction(action = PlayAction.ADD_TIME, failureMessage = "Failed to add time") {
            addTimeUseCase(gameId = gameId, minutes = minutes, addedMinutes = addedMinutes)
        }
    }

    /** Ends the game for good, as a victory when [isWon], else a defeat, as the game master chose. */
    /** The game master opened the end of the game, or chose how it ends: the reminder to choose goes. */
    fun onEndResultEdited() = _uiState.update { uiState -> uiState.copy(isEndResultMissing = false) }

    // The game master says how it ends, nothing is chosen for them: without a choice, they are reminded
    fun onEndConfirmed(isWon: Boolean?) {
        if (isWon == null) {
            _uiState.update { uiState -> uiState.copy(isEndResultMissing = true) }
            return
        }
        runAction(action = PlayAction.END, failureMessage = "Failed to end the game") {
            endGameUseCase(gameId = gameId, isWon = isWon)
        }
    }

    fun onKickConfirmed(playerId: String) {
        runAction(action = PlayAction.KICK, failureMessage = "Failed to exclude a player") {
            kickPlayerUseCase(gameId = gameId, playerId = playerId)
        }
    }

    fun onLeaveConfirmed() {
        close(action = PlayAction.LEAVE, failureMessage = "Failed to leave the game") {
            leaveGameUseCase(gameId = gameId)
        }
    }

    fun onDeleteConfirmed() {
        close(action = PlayAction.DELETE, failureMessage = "Failed to delete the game") {
            cancelGameUseCase(gameId = gameId)
        }
    }

    // One action at a time; what changed comes back through the game, which the screen observes
    private fun runAction(
        action: PlayAction,
        failureMessage: String,
        missionId: String? = null,
        hintId: String? = null,
        block: suspend () -> Unit,
    ) {
        if (_uiState.value.action != null) return
        viewModelScope.launch {
            _uiState.update { uiState ->
                uiState.copy(action = action, actionMissionId = missionId, actionHintId = hintId)
            }
            try {
                block()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { failureMessage }

                _event.send(PlayEvent.ShowError(error = exception.toGameError()))
            } finally {
                _uiState.update { uiState ->
                    uiState.copy(action = null, actionMissionId = null, actionHintId = null)
                }
                _event.send(PlayEvent.ActionFinished)
            }
        }
    }

    /**
     * Runs what takes the user out of the game, then closes the screen; tells a failure instead. The
     * game stops being observed first: an observation refused meanwhile would leave the Android SDK
     * late on the others (see docs/KMP/01_MODULE_DATA.md).
     */
    private fun close(action: PlayAction, failureMessage: String, block: suspend () -> Unit) {
        if (_uiState.value.action != null) return
        viewModelScope.launch {
            _uiState.update { uiState ->
                uiState.copy(action = action)
            }
            watching?.cancelAndJoin()
            watchingChat?.cancelAndJoin()
            watchingMissions?.cancelAndJoin()
            watchingMissions = null
            watchingJournal?.cancelAndJoin()
            watchingJournal = null
            watchingHints?.cancelAndJoin()
            watchingPreparedHints?.cancelAndJoin()
            watchingPreparedHints = null
            try {
                block()

                _event.send(PlayEvent.Closed)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { failureMessage }

                watch()
                _event.send(PlayEvent.ShowError(error = exception.toGameError()))
                _event.send(PlayEvent.ActionFinished)
            } finally {
                _uiState.update { uiState ->
                    uiState.copy(action = null)
                }
            }
        }
    }

    private fun availableGame(): Game? =
        (_uiState.value.state as? GameState.Available)?.game

    data class PlayUIState(
        // Null until the first read
        val state: GameState? = null,
        // The time left, in whole seconds rounded up; null while a running timer waits for the clock
        val remaining: Duration? = null,
        // The action under way, if any
        val action: PlayAction? = null,
        // The latest message of the chat, and whether the chat was read yet
        val lastMessage: ChatMessage? = null,
        val hasReadChat: Boolean = false,
        // The messages of the other members not read yet, since the game screen opened
        val unreadMessages: Int = 0,
        // Null until read: every mission for the game master, the unlocked ones for a player
        val missions: List<Mission>? = null,
        // For the game master: the latest entry of the journal, and whether it was read yet
        val lastJournalEntry: JournalEntry? = null,
        val hasReadJournal: Boolean = false,
        // The mission whose answer is being checked
        val answeringMissionId: String? = null,
        // The mission the action under way is about, if any
        val actionMissionId: String? = null,
        // The hints sent, the newest first; null until read
        val hints: List<Hint>? = null,
        // For a player: the hints just arrived, typed letter by letter until done
        val typedHintIds: Set<String> = emptySet(),
        // Whether the player muted the sounds of the game on this phone
        val isSoundMuted: Boolean = false,
        // The hint the action under way is about, if any
        val actionHintId: String? = null,
        // The images of the hints read, by hint, and those that failed
        val hintImages: Map<String, ByteArray> = emptyMap(),
        val failedHintImageIds: Set<String> = emptySet(),
        // The image picked for the hint being written, and the part of it sent while it is sent
        val hintImage: ByteArray? = null,
        val hintUploadProgress: Float? = null,
        // What is wrong with the text of the hint being written, told under it when sent
        val hintTextError: GameError? = null,
        // The end of the game was confirmed without saying whether it is a victory or a defeat
        val isEndResultMissing: Boolean = false,
        // For the game master: the hints prepared in the scenario of the game; null until read
        val preparedHints: List<PreparedHint>? = null,
        // The second of the count at the launch, 3 to 1, or null: the intro follows it
        val countdown: Int? = null,
        // The game ended while the screen was open: its end is revealed
        val hasEndedWhileOpen: Boolean = false,
        // The epilogue of its scenario that tells its end, once over, if it has one
        val epilogue: String? = null,
        // The messages of the chat, all of them, counted once the game is over; null until counted, or
        // when they could not be
        val messageCount: Int? = null,
    ) {
        /**
         * The figures of the game, once its missions are read: the same for every member. The hints
         * are counted by the game, which keeps the count once they are taken away a day after its end
         * (ADR-0008); a game played before it counted them has its hints still.
         */
        val recap: GameRecap?
            get() = missions?.let { missions ->
                val sentHintCount = (state as? GameState.Available)?.game?.sentHintCount ?: 0
                GameRecap.of(missions = missions, hintCount = maxOf(sentHintCount, hints.orEmpty().size), messageCount = messageCount)
            }

        /** The missions solved, which hold back the prepared hints of their condition. */
        val solvedMissionIds: Set<String>
            get() = missions.orEmpty().filter { mission -> mission.state == MissionState.SOLVED }.mapTo(mutableSetOf()) { mission -> mission.id }
    }

    enum class PlayAction {
        PAUSE,
        RESUME,
        ADD_TIME,
        END,
        KICK,
        LEAVE,
        DELETE,
        UNLOCK,
        VALIDATE,
        SEND_HINT,
        SEND_PREPARED_HINT,
        CANCEL_HINT_TRIGGER,
        DELETE_HINT,
    }

    sealed interface PlayEvent {
        data object Closed : PlayEvent

        /** An action is over, done or failed: its dialog closes. */
        data object ActionFinished : PlayEvent

        data class ShowError(val error: GameError) : PlayEvent

        /** The server checked an answer: right, the mission shows solved through the game. */
        data class AnswerChecked(val missionId: String, val isCorrect: Boolean) : PlayEvent

        /** A hint the player had not seen arrived: the screen shows a banner. */
        data object HintReceived : PlayEvent

        /** The game master may write a hint: its sheet opens, empty. */
        data object HintSheetOpened : PlayEvent

        /** The hint of the game master is sent: its dialog empties. */
        data object HintSent : PlayEvent

        /** Back from the scan: what its QR code did. */
        data class MissionScanned(val scan: QrScan) : PlayEvent
    }

    private companion object {
        // Shorter than a second: the timer changes second as soon as it should
        val TICK = 200.milliseconds
        val EXPIRY_RETRY = 2.seconds
        const val COVERED_EXPIRY_TRIES = 5
        val DUE_HINTS_RETRY = 3.seconds
        const val DUE_HINTS_TRIES = 3
        const val COUNTDOWN_SECONDS = 3
    }
}

// A part of a second counts as a whole one: the timer shows 00:01 until it reaches zero
private fun Duration.roundedUpToSeconds(): Duration =
    ((inWholeMilliseconds + 999) / 1000).seconds
