package fr.skyle.escapy.ui.screen.play

import androidx.lifecycle.viewModelScope
import fr.skyle.escapy.domain.exception.GameFinishedException
import fr.skyle.escapy.domain.exception.MissionClosedException
import fr.skyle.escapy.domain.exception.NetworkUnavailableException
import fr.skyle.escapy.domain.model.GameEnd
import fr.skyle.escapy.domain.model.GameResult
import fr.skyle.escapy.domain.model.GameState
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.domain.model.GameTimer
import fr.skyle.escapy.domain.model.HintTrigger
import fr.skyle.escapy.domain.model.IntroSound
import fr.skyle.escapy.domain.model.MissionState
import fr.skyle.escapy.domain.model.QrScan
import fr.skyle.escapy.domain.model.QrScanResult
import fr.skyle.escapy.fake.FakeAddTimeUseCase
import fr.skyle.escapy.fake.FakeCancelGameUseCase
import fr.skyle.escapy.fake.FakeCancelHintTriggerUseCase
import fr.skyle.escapy.fake.FakeCountMessagesUseCase
import fr.skyle.escapy.fake.FakeDeleteHintUseCase
import fr.skyle.escapy.fake.FakeEndGameUseCase
import fr.skyle.escapy.fake.FakeEstimateServerClockOffsetUseCase
import fr.skyle.escapy.fake.FakeExpireGameUseCase
import fr.skyle.escapy.fake.FakeGameAlert
import fr.skyle.escapy.fake.FakeGetEpilogueUseCase
import fr.skyle.escapy.fake.FakeKickPlayerUseCase
import fr.skyle.escapy.fake.FakeLeaveGameUseCase
import fr.skyle.escapy.fake.FakeLoadHintImageUseCase
import fr.skyle.escapy.fake.FakePauseGameUseCase
import fr.skyle.escapy.fake.FakeResumeGameUseCase
import fr.skyle.escapy.fake.FakeSendDueHintsUseCase
import fr.skyle.escapy.fake.FakeSendHintUseCase
import fr.skyle.escapy.fake.FakeSendImageHintUseCase
import fr.skyle.escapy.fake.FakeSendPreparedHintUseCase
import fr.skyle.escapy.fake.FakeSoundPlayer
import fr.skyle.escapy.fake.FakeSubmitAnswerUseCase
import fr.skyle.escapy.fake.FakeUnlockMissionUseCase
import fr.skyle.escapy.fake.FakeValidateMissionUseCase
import fr.skyle.escapy.fake.FakeWatchGameUseCase
import fr.skyle.escapy.fake.FakeWatchHintsUseCase
import fr.skyle.escapy.fake.FakeWatchJournalUseCase
import fr.skyle.escapy.fake.FakeWatchMessagesUseCase
import fr.skyle.escapy.fake.FakeWatchMissionsUseCase
import fr.skyle.escapy.fake.FakeWatchPreparedHintsUseCase
import fr.skyle.escapy.fake.answerEntry
import fr.skyle.escapy.fake.chatMessage
import fr.skyle.escapy.fake.game
import fr.skyle.escapy.fake.gameMember
import fr.skyle.escapy.fake.hint
import fr.skyle.escapy.fake.mission
import fr.skyle.escapy.fake.preparedHint
import fr.skyle.escapy.platform.sound.GameSound
import fr.skyle.escapy.platform.sound.SoundSettings
import fr.skyle.escapy.test.MainDispatcherTest
import fr.skyle.escapy.ui.core.error.GameError
import fr.skyle.escapy.ui.core.mission.ScannedMissions
import fr.skyle.escapy.ui.screen.play.ui.PlayViewModel
import fr.skyle.escapy.ui.screen.play.ui.PlayViewModel.PlayEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class PlayViewModelTest : MainDispatcherTest() {

    private val watchGameUseCase = FakeWatchGameUseCase()
    private val watchMessagesUseCase = FakeWatchMessagesUseCase()
    private val estimateServerClockOffsetUseCase = FakeEstimateServerClockOffsetUseCase()
    private val pauseGameUseCase = FakePauseGameUseCase()
    private val addTimeUseCase = FakeAddTimeUseCase()
    private val endGameUseCase = FakeEndGameUseCase()
    private val getEpilogueUseCase = FakeGetEpilogueUseCase()
    private val countMessagesUseCase = FakeCountMessagesUseCase()
    private val scannedMissions = ScannedMissions()
    private val expireGameUseCase = FakeExpireGameUseCase()
    private val leaveGameUseCase = FakeLeaveGameUseCase()
    private val watchMissionsUseCase = FakeWatchMissionsUseCase()
    private val submitAnswerUseCase = FakeSubmitAnswerUseCase()
    private val validateMissionUseCase = FakeValidateMissionUseCase()
    private val watchJournalUseCase = FakeWatchJournalUseCase()
    private val watchHintsUseCase = FakeWatchHintsUseCase()
    private val sendHintUseCase = FakeSendHintUseCase()
    private val deleteHintUseCase = FakeDeleteHintUseCase()
    private val gameAlert = FakeGameAlert()
    private val sendImageHintUseCase = FakeSendImageHintUseCase()
    private val loadHintImageUseCase = FakeLoadHintImageUseCase()
    private val watchPreparedHintsUseCase = FakeWatchPreparedHintsUseCase()
    private val sendPreparedHintUseCase = FakeSendPreparedHintUseCase()
    private val sendDueHintsUseCase = FakeSendDueHintsUseCase()
    private val cancelHintTriggerUseCase = FakeCancelHintTriggerUseCase()
    private val soundPlayer = FakeSoundPlayer()
    private val soundSettings = SoundSettings()

    // The device clock moves with the virtual time of the test, as delay() does
    private val clock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(START_MS + mainScheduler.currentTime)
    }

    private val player = gameMember(userId = "player")

    private val viewModels = mutableListOf<PlayViewModel>()

    private fun viewModel() =
        PlayViewModel(
            gameId = "game",
            watchGameUseCase = watchGameUseCase,
            watchMessagesUseCase = watchMessagesUseCase,
            estimateServerClockOffsetUseCase = estimateServerClockOffsetUseCase,
            pauseGameUseCase = pauseGameUseCase,
            resumeGameUseCase = FakeResumeGameUseCase(),
            addTimeUseCase = addTimeUseCase,
            endGameUseCase = endGameUseCase,
            expireGameUseCase = expireGameUseCase,
            kickPlayerUseCase = FakeKickPlayerUseCase(),
            leaveGameUseCase = leaveGameUseCase,
            cancelGameUseCase = FakeCancelGameUseCase(),
            watchMissionsUseCase = watchMissionsUseCase,
            submitAnswerUseCase = submitAnswerUseCase,
            unlockMissionUseCase = FakeUnlockMissionUseCase(),
            validateMissionUseCase = validateMissionUseCase,
            watchJournalUseCase = watchJournalUseCase,
            watchHintsUseCase = watchHintsUseCase,
            sendHintUseCase = sendHintUseCase,
            deleteHintUseCase = deleteHintUseCase,
            sendImageHintUseCase = sendImageHintUseCase,
            loadHintImageUseCase = loadHintImageUseCase,
            watchPreparedHintsUseCase = watchPreparedHintsUseCase,
            sendPreparedHintUseCase = sendPreparedHintUseCase,
            sendDueHintsUseCase = sendDueHintsUseCase,
            cancelHintTriggerUseCase = cancelHintTriggerUseCase,
            getEpilogueUseCase = getEpilogueUseCase,
            countMessagesUseCase = countMessagesUseCase,
            gameAlert = gameAlert,
            scannedMissions = scannedMissions,
            soundPlayer = soundPlayer,
            soundSettings = soundSettings,
            clock = clock,
        ).also { viewModel -> viewModels += viewModel }

    /**
     * A test whose ViewModels stop at its end, as a screen closing clears them: their timer would keep
     * the virtual time going when runTest runs what is left.
     */
    private fun playTest(body: suspend TestScope.() -> Unit) = runTest {
        try {
            body()
        } finally {
            viewModels.forEach { viewModel -> viewModel.viewModelScope.cancel() }
        }
    }

    /** A running game that ends [endsIn] after the start, by the clock of the server. */
    private fun running(endsIn: Duration, serverAhead: Duration = Duration.ZERO, addedMinutes: Int = 0, isMaster: Boolean = true) =
        GameState.Available(
            game = game(
                isMaster = isMaster,
                status = GameStatus.RUNNING,
                timer = GameTimer(
                    endsAt = Instant.fromEpochMilliseconds(START_MS) + serverAhead + endsIn,
                    remaining = null,
                    addedMinutes = addedMinutes,
                ),
            ),
            players = listOf(player),
        )

    @Test
    fun `the timer counts down by the clock of the server`() = playTest {
        // Given: the server is 19 seconds ahead of the device
        estimateServerClockOffsetUseCase.offsets = listOf(19.seconds)
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }

        // When
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, serverAhead = 19.seconds))
        val atStart = viewModel.uiState.value.remaining
        advanceTimeBy(3_100)

        // Then
        assertEquals(expected = 10.minutes, actual = atStart)
        assertEquals(expected = 10.minutes - 3.seconds, actual = viewModel.uiState.value.remaining)
    }

    @Test
    fun `a running timer waits for the clock`() = playTest {
        // Given: no estimate comes yet
        estimateServerClockOffsetUseCase.offsets = emptyList()
        val viewModel = viewModel()

        // When
        watchGameUseCase.states.emit(running(endsIn = 10.minutes))

        // Then
        assertNull(viewModel.uiState.value.remaining)
    }

    @Test
    fun `without the server the timer falls back on the device clock`() = playTest {
        // Given
        estimateServerClockOffsetUseCase.offsets = emptyList()
        estimateServerClockOffsetUseCase.failure = NetworkUnavailableException()
        val viewModel = viewModel()

        // When
        watchGameUseCase.states.emit(running(endsIn = 10.minutes))

        // Then
        assertEquals(expected = 10.minutes, actual = viewModel.uiState.value.remaining)
    }

    @Test
    fun `a paused game shows the time it kept without waiting for the clock`() = playTest {
        // Given: no estimate ever comes
        estimateServerClockOffsetUseCase.offsets = emptyList()
        val viewModel = viewModel()

        // When
        watchGameUseCase.states.emit(
            GameState.Available(
                game = game(isMaster = false, status = GameStatus.PAUSED, timer = GameTimer(endsAt = null, remaining = 90.seconds, addedMinutes = 0)),
                players = listOf(player),
            ),
        )
        advanceTimeBy(5_000)

        // Then
        assertEquals(expected = 90.seconds, actual = viewModel.uiState.value.remaining)
    }

    @Test
    fun `at zero the server is asked to record the time up then again a little later only`() = playTest {
        // Given
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        watchGameUseCase.states.emit(running(endsIn = 2.seconds))

        // When
        advanceTimeBy(2_100)
        val callsAtZero = expireGameUseCase.calls.size
        advanceTimeBy(1_000)
        val callsSoonAfter = expireGameUseCase.calls.size
        advanceTimeBy(1_500)

        // Then
        assertEquals(expected = Duration.ZERO, actual = viewModel.uiState.value.remaining)
        assertEquals(expected = 1, actual = callsAtZero)
        assertEquals(expected = 1, actual = callsSoonAfter)
        assertEquals(expected = 2, actual = expireGameUseCase.calls.size)
    }

    @Test
    fun `no other call asks the time up while one is under way`() = playTest {
        // Given: the function takes its time to wake up
        val gate = CompletableDeferred<Unit>()
        expireGameUseCase.gate = gate
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        watchGameUseCase.states.emit(running(endsIn = 1.seconds))

        // When
        advanceTimeBy(6_000)
        val callsWhileWaiting = expireGameUseCase.calls.size
        gate.complete(Unit)
        advanceTimeBy(1_000)
        val callsSoonAfterTheAnswer = expireGameUseCase.calls.size
        advanceTimeBy(1_500)

        // Then
        assertEquals(expected = 1, actual = callsWhileWaiting)
        assertEquals(expected = 1, actual = callsSoonAfterTheAnswer)
        assertEquals(expected = 2, actual = expireGameUseCase.calls.size)
    }

    @Test
    fun `the time up is asked at the end while another screen covers the game and a few times only`() = playTest {
        // Given: the chat over the game screen, which nobody watches
        viewModel()
        watchGameUseCase.states.emit(running(endsIn = 2.seconds))

        // When
        advanceTimeBy(1_900)
        val callsBefore = expireGameUseCase.calls.size
        advanceTimeBy(200)
        val callsAtZero = expireGameUseCase.calls.size
        advanceTimeBy(60_000)

        // Then
        assertEquals(expected = 0, actual = callsBefore)
        assertEquals(expected = 1, actual = callsAtZero)
        assertEquals(expected = 5, actual = expireGameUseCase.calls.size)
    }

    @Test
    fun `adding time sends the minutes already added as the user saw them`() = playTest {
        // Given
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, addedMinutes = 5))

        // When
        viewModel.onAddTimeConfirmed(minutes = 10)

        // Then
        assertEquals(expected = listOf("game:10:5"), actual = addTimeUseCase.calls)
        assertEquals(expected = PlayEvent.ActionFinished, actual = viewModel.event.first())
        assertNull(viewModel.uiState.value.action)
    }

    @Test
    fun `the game master ends the game as a victory or a defeat`() = playTest {
        // Given
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes))

        // When
        viewModel.onEndConfirmed(isWon = true)
        viewModel.event.first()
        viewModel.onEndConfirmed(isWon = false)

        // Then
        assertEquals(expected = listOf("game:won", "game:lost"), actual = endGameUseCase.calls)
    }

    @Test
    fun `ending without saying how is reminded in the dialog and sends nothing`() = playTest {
        // Given
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes))

        // When
        viewModel.onEndConfirmed(isWon = null)
        val reminded = viewModel.uiState.value.isEndResultMissing
        viewModel.onEndResultEdited()

        // Then
        assertTrue(reminded)
        assertFalse(viewModel.uiState.value.isEndResultMissing)
        assertEquals(expected = emptyList(), actual = endGameUseCase.calls)
    }

    @Test
    fun `back from the scan what its code did is told once`() = playTest {
        // Given
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes))
        val scan = QrScan(result = QrScanResult.UNLOCKED, missionId = "cellar", missionTitle = "La cave")

        // When
        scannedMissions.post(gameId = "other", scan = scan)
        scannedMissions.post(gameId = "game", scan = scan)

        // Then
        assertEquals(expected = PlayEvent.MissionScanned(scan = scan), actual = viewModel.event.first())
        assertNull(scannedMissions.latest.value)
    }

    @Test
    fun `a scan that solves the last final mission is left to the victory`() = playTest {
        // Given
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes))
        watchMissionsUseCase.missions.emit(
            listOf(mission(id = "door", state = MissionState.SOLVED).copy(isFinal = true), mission(id = "safe").copy(isFinal = true)),
        )

        // When
        scannedMissions.post(gameId = "game", scan = QrScan(result = QrScanResult.SOLVED, missionId = "safe", missionTitle = "Le coffre"))
        viewModel.onEndConfirmed(isWon = true)

        // Then: the next event is the one of the action, nothing came before
        assertEquals(expected = PlayEvent.ActionFinished, actual = viewModel.event.first())
        assertNull(scannedMissions.latest.value)
    }

    @Test
    fun `a failure to pause is told and closes nothing`() = playTest {
        // Given
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes))
        pauseGameUseCase.failure = GameFinishedException()

        // When
        viewModel.onPauseClicked()

        // Then
        assertEquals(
            expected = listOf(PlayEvent.ShowError(error = GameError.GAME_FINISHED), PlayEvent.ActionFinished),
            actual = viewModel.event.take(2).toList(),
        )
    }

    @Test
    fun `a player who leaves stops observing the game then closes the screen`() = playTest {
        // Given
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = false))
        val gate = CompletableDeferred<Unit>()
        leaveGameUseCase.gate = gate

        // When
        viewModel.onLeaveConfirmed()
        val observedWhileLeaving = watchGameUseCase.states.subscriptionCount.value
        val chatObservedWhileLeaving = watchMessagesUseCase.messages.subscriptionCount.value
        val missionsObservedWhileLeaving = watchMissionsUseCase.missions.subscriptionCount.value
        gate.complete(Unit)

        // Then
        assertEquals(expected = 0, actual = observedWhileLeaving)
        assertEquals(expected = 0, actual = chatObservedWhileLeaving)
        assertEquals(expected = 0, actual = missionsObservedWhileLeaving)
        assertEquals(expected = listOf("game"), actual = leaveGameUseCase.calls)
        assertEquals(expected = PlayEvent.Closed, actual = viewModel.event.first())
    }

    @Test
    fun `the timer is not computed again while the screen does not show it`() = playTest {
        // Given: nobody observes the state
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 2.seconds))

        // When
        advanceTimeBy(5_000)

        // Then
        assertEquals(expected = 2.seconds, actual = viewModel.uiState.value.remaining)
    }

    @Test
    fun `the latest message of the chat is shown and a chat without any is told so`() = playTest {
        // Given
        val viewModel = viewModel()

        // When
        watchMessagesUseCase.messages.emit(emptyList())
        val beforeAnyMessage = viewModel.uiState.value
        watchMessagesUseCase.messages.emit(listOf(chatMessage(id = "1"), chatMessage(id = "2", text = "Regardez sous le tapis")))

        // Then
        assertTrue(beforeAnyMessage.hasReadChat)
        assertNull(beforeAnyMessage.lastMessage)
        assertEquals(expected = "Regardez sous le tapis", actual = viewModel.uiState.value.lastMessage?.text)
    }

    @Test
    fun `a player answers a mission and the server says whether it is right`() = playTest {
        // Given
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = false))
        watchMissionsUseCase.missions.emit(listOf(mission(id = "safe")))
        submitAnswerUseCase.isCorrect = true

        // When
        viewModel.onAnswerSubmitted(missionId = "safe", answer = "0427")

        // Then
        assertEquals(expected = listOf(false), actual = watchMissionsUseCase.asMaster)
        assertEquals(expected = listOf("safe"), actual = viewModel.uiState.value.missions?.map { mission -> mission.id })
        assertEquals(expected = listOf("safe:0427"), actual = submitAnswerUseCase.calls)
        assertEquals(expected = PlayEvent.AnswerChecked(missionId = "safe", isCorrect = true), actual = viewModel.event.first())
        assertNull(viewModel.uiState.value.answeringMissionId)
    }

    @Test
    fun `an answer is sent once at a time and never empty`() = playTest {
        // Given
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = false))
        submitAnswerUseCase.gate = CompletableDeferred()

        // When
        viewModel.onAnswerSubmitted(missionId = "safe", answer = "   ")
        viewModel.onAnswerSubmitted(missionId = "safe", answer = "0427")
        viewModel.onAnswerSubmitted(missionId = "safe", answer = "0428")

        // Then
        assertEquals(expected = listOf("safe:0427"), actual = submitAnswerUseCase.calls)
        assertEquals(expected = "safe", actual = viewModel.uiState.value.answeringMissionId)
    }

    @Test
    fun `an empty answer is told rather than sent`() = playTest {
        // Given
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = false))

        // When
        viewModel.onAnswerSubmitted(missionId = "safe", answer = " ")

        // Then
        assertEquals(expected = PlayEvent.ShowError(error = GameError.MISSING_ANSWER), actual = viewModel.event.first())
        assertEquals(expected = emptyList(), actual = submitAnswerUseCase.calls)
    }

    @Test
    fun `an answer sent as another player used the last attempt is told closed`() = playTest {
        // Given: one attempt left, which another player uses while this answer travels
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = false))
        watchMissionsUseCase.missions.emit(listOf(mission(id = "side", wrongAnswerCount = 2, maxAttempts = 3)))
        submitAnswerUseCase.gate = CompletableDeferred()
        submitAnswerUseCase.failure = MissionClosedException()
        viewModel.onAnswerSubmitted(missionId = "side", answer = "1111")

        // When
        watchMissionsUseCase.missions.emit(listOf(mission(id = "side", state = MissionState.CLOSED, wrongAnswerCount = 3, maxAttempts = 3)))
        submitAnswerUseCase.gate?.complete(Unit)

        // Then
        assertEquals(expected = PlayEvent.ShowError(error = GameError.MISSION_CLOSED), actual = viewModel.event.first())
        assertNull(viewModel.uiState.value.answeringMissionId)
        assertEquals(expected = MissionState.CLOSED, actual = viewModel.uiState.value.missions?.single()?.state)
        assertEquals(expected = 0, actual = viewModel.uiState.value.missions?.single()?.attemptsLeft)
    }

    @Test
    fun `the game master observes every mission and validates one`() = playTest {
        // Given
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = true))

        // When
        viewModel.onValidateConfirmed(missionId = "safe")

        // Then
        assertEquals(expected = listOf(true), actual = watchMissionsUseCase.asMaster)
        assertEquals(expected = listOf("safe"), actual = validateMissionUseCase.calls)
        assertEquals(expected = PlayEvent.ActionFinished, actual = viewModel.event.first())
    }

    @Test
    fun `the game master sees the latest entry of the journal`() = playTest {
        // Given
        val masterViewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = true))

        // When
        watchJournalUseCase.journal.emit(emptyList())
        val beforeAnyEntry = masterViewModel.uiState.value
        watchJournalUseCase.journal.emit(listOf(answerEntry(id = "2", answer = "0427"), answerEntry(id = "1")))

        // Then
        assertTrue(beforeAnyEntry.hasReadJournal)
        assertNull(beforeAnyEntry.lastJournalEntry)
        assertEquals(expected = "2", actual = masterViewModel.uiState.value.lastJournalEntry?.id)
        assertEquals(expected = listOf("game"), actual = watchJournalUseCase.calls)
    }

    @Test
    fun `a player never asks for the journal nor the prepared hints`() = playTest {
        // Given
        viewModel()

        // When
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = false))

        // Then
        assertTrue(watchJournalUseCase.calls.isEmpty())
        assertTrue(watchPreparedHintsUseCase.calls.isEmpty())
    }

    @Test
    fun `a message of another member rings and waits to be read and never those already there`() = playTest {
        // Given
        val viewModel = viewModel()
        watchMessagesUseCase.messages.emit(listOf(chatMessage(id = "old")))
        val atFirstRead = viewModel.uiState.value.unreadMessages

        // When: one of mine, then one of another member
        watchMessagesUseCase.messages.emit(listOf(chatMessage(id = "old"), chatMessage(id = "mine", isMine = true)))
        watchMessagesUseCase.messages.emit(
            listOf(chatMessage(id = "old"), chatMessage(id = "mine", isMine = true), chatMessage(id = "new")),
        )

        // Then
        assertEquals(expected = 0, actual = atFirstRead)
        assertEquals(expected = 1, actual = viewModel.uiState.value.unreadMessages)
        assertEquals(expected = 1, actual = gameAlert.messageAlerts)
    }

    @Test
    fun `the chat open reads its messages without ringing`() = playTest {
        // Given
        val viewModel = viewModel()
        watchMessagesUseCase.messages.emit(listOf(chatMessage(id = "old")))
        watchMessagesUseCase.messages.emit(listOf(chatMessage(id = "old"), chatMessage(id = "new")))

        // When: the chat opens, a message arrives in it, then the game screen shows again
        viewModel.onChatOpened()
        val unreadInChat = viewModel.uiState.value.unreadMessages
        watchMessagesUseCase.messages.emit(listOf(chatMessage(id = "old"), chatMessage(id = "new"), chatMessage(id = "later")))
        viewModel.onShown()

        // Then
        assertEquals(expected = 0, actual = unreadInChat)
        assertEquals(expected = 0, actual = viewModel.uiState.value.unreadMessages)
        assertEquals(expected = 1, actual = gameAlert.messageAlerts)
    }

    @Test
    fun `a player is alerted once of the hints they had not seen and never of those already there`() = playTest {
        // Given
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = false))

        // When: one already there, then two at once, then one removed
        watchHintsUseCase.hints.emit(listOf(hint(id = "old")))
        val alertsAtFirstRead = gameAlert.alerts
        watchHintsUseCase.hints.emit(listOf(hint(id = "b"), hint(id = "a"), hint(id = "old")))
        watchHintsUseCase.hints.emit(listOf(hint(id = "b"), hint(id = "old")))

        // Then
        assertEquals(expected = 0, actual = alertsAtFirstRead)
        assertEquals(expected = 1, actual = gameAlert.alerts)
        assertEquals(expected = PlayEvent.HintReceived, actual = viewModel.event.first())
        assertEquals(expected = listOf("b", "old"), actual = viewModel.uiState.value.hints?.map { hint -> hint.id })
    }

    @Test
    fun `a player sees the hints just arrived typed and the old ones whole`() = playTest {
        // Given
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = false))
        watchHintsUseCase.hints.emit(listOf(hint(id = "old")))

        // When
        watchHintsUseCase.hints.emit(listOf(hint(id = "new"), hint(id = "old")))
        val typed = viewModel.uiState.value.typedHintIds
        viewModel.onHintTyped(hintId = "new")

        // Then
        assertEquals(expected = setOf("new"), actual = typed)
        assertTrue(viewModel.uiState.value.typedHintIds.isEmpty())
    }

    @Test
    fun `a player hears a mission solved and mutes the sounds for every game`() = playTest {
        // Given
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = false))
        watchMissionsUseCase.missions.emit(listOf(mission(id = "safe")))

        // When
        watchMissionsUseCase.missions.emit(listOf(mission(id = "safe", state = MissionState.SOLVED)))
        viewModel.onSoundToggled()
        watchMissionsUseCase.missions.emit(listOf(mission(id = "safe", state = MissionState.SOLVED), mission(id = "door", state = MissionState.SOLVED)))

        // Then
        assertEquals(expected = listOf(GameSound.MISSION_SOLVED), actual = soundPlayer.played)
        assertTrue(viewModel.uiState.value.isSoundMuted)
        assertTrue(soundSettings.isMuted.value)
    }

    @Test
    fun `the launch counts three seconds once the game is read then plays the intro`() = playTest {
        // Given
        val viewModel = viewModel()
        viewModel.onLaunched()
        val game = running(endsIn = 10.minutes, isMaster = false)

        // When
        watchGameUseCase.states.emit(game.copy(game = game.game.copy(introSound = IntroSound.SUSPENSE)))
        runCurrent()
        val first = viewModel.uiState.value.countdown
        advanceTimeBy(1_000)
        runCurrent()
        val second = viewModel.uiState.value.countdown
        advanceTimeBy(2_000)
        runCurrent()
        viewModel.onLaunched()
        advanceTimeBy(3_000)
        runCurrent()

        // Then
        assertEquals(expected = 3, actual = first)
        assertEquals(expected = 2, actual = second)
        assertEquals(expected = null, actual = viewModel.uiState.value.countdown)
        assertEquals(
            expected = listOf(GameSound.COUNTDOWN, GameSound.COUNTDOWN, GameSound.COUNTDOWN, GameSound.INTRO_SUSPENSE),
            actual = soundPlayer.played,
        )
    }

    @Test
    fun `an end reached while the screen is open is revealed and one already over is not`() = playTest {
        // Given
        val watching = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = false))
        val before = watching.uiState.value.hasEndedWhileOpen

        // When
        val over = GameState.Available(
            game = game(
                isMaster = false,
                status = GameStatus.FINISHED,
                timer = GameTimer(endsAt = null, remaining = Duration.ZERO, addedMinutes = 0),
                end = GameEnd(result = GameResult.WON, played = 20.minutes),
            ),
            players = listOf(player),
        )
        watchGameUseCase.states.emit(over)
        val opened = viewModel()
        watchGameUseCase.states.emit(over)

        // Then
        assertFalse(before)
        assertTrue(watching.uiState.value.hasEndedWhileOpen)
        assertFalse(opened.uiState.value.hasEndedWhileOpen)
    }

    @Test
    fun `the epilogue that tells the end is read once the game is over and never before`() = playTest {
        // Given
        getEpilogueUseCase.epilogues = mapOf(GameResult.WON to "Le jour se lève.", GameResult.TIME_UP to "La nuit tombe.")
        val watching = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = false))
        val callsBefore = getEpilogueUseCase.calls.toList()

        // When
        val over = GameState.Available(
            game = game(
                isMaster = false,
                status = GameStatus.FINISHED,
                timer = GameTimer(endsAt = null, remaining = Duration.ZERO, addedMinutes = 0),
                end = GameEnd(result = GameResult.TIME_UP, played = 60.minutes),
            ),
            players = listOf(player),
        )
        watchGameUseCase.states.emit(over)
        watchGameUseCase.states.emit(over)

        // Then
        assertTrue(callsBefore.isEmpty())
        assertEquals(expected = listOf("game:TIME_UP"), actual = getEpilogueUseCase.calls)
        assertEquals(expected = "La nuit tombe.", actual = watching.uiState.value.epilogue)
    }

    @Test
    fun `the messages are counted once the game is over and the recap adds the missions and hints`() = playTest {
        // Given
        countMessagesUseCase.messageCount = 248
        val watching = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = false))
        watchMissionsUseCase.missions.emit(
            listOf(mission(id = "safe", state = MissionState.SOLVED), mission(id = "door"), mission(id = "hidden", state = MissionState.LOCKED)),
        )
        watchHintsUseCase.hints.emit(listOf(hint(id = "carpet"), hint(id = "clock")))
        val callsBefore = countMessagesUseCase.calls.toList()

        // When
        val over = GameState.Available(
            game = game(
                isMaster = false,
                status = GameStatus.FINISHED,
                timer = GameTimer(endsAt = null, remaining = Duration.ZERO, addedMinutes = 0),
                end = GameEnd(result = GameResult.WON, played = 42.minutes),
            ),
            players = listOf(player),
        )
        watchGameUseCase.states.emit(over)
        watchGameUseCase.states.emit(over)

        // Then
        assertTrue(callsBefore.isEmpty())
        assertEquals(expected = listOf("game"), actual = countMessagesUseCase.calls)
        val recap = watching.uiState.value.recap
        assertEquals(expected = 248, actual = recap?.messageCount)
        assertEquals(expected = 2, actual = recap?.hintCount)
        assertEquals(expected = 1, actual = recap?.solvedMissionCount)
        assertEquals(expected = listOf("safe", "door"), actual = recap?.missions?.map { mission -> mission.id })
    }

    @Test
    fun `the recap counts the hints from the game once they are taken away`() = playTest {
        // Given
        val watching = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = false))
        watchMissionsUseCase.missions.emit(listOf(mission(id = "safe", state = MissionState.SOLVED)))
        watchHintsUseCase.hints.emit(emptyList())

        // When
        watchGameUseCase.states.emit(
            GameState.Available(
                game = game(
                    isMaster = false,
                    status = GameStatus.FINISHED,
                    timer = GameTimer(endsAt = null, remaining = Duration.ZERO, addedMinutes = 0),
                    end = GameEnd(result = GameResult.WON, played = 42.minutes),
                    sentHintCount = 3,
                ),
                players = listOf(player),
            ),
        )

        // Then
        assertEquals(expected = 3, actual = watching.uiState.value.recap?.hintCount)
    }

    @Test
    fun `the game master is never alerted of the hints they send`() = playTest {
        // Given
        viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = true))

        // When
        watchHintsUseCase.hints.emit(emptyList())
        watchHintsUseCase.hints.emit(listOf(hint(id = "carpet")))

        // Then
        assertEquals(expected = 0, actual = gameAlert.alerts)
    }

    @Test
    fun `the game master sends a hint then removes it`() = playTest {
        // Given
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = true))

        // When
        viewModel.onHintSendClicked(text = "   ")
        viewModel.onHintSendClicked(text = "Regardez sous le tapis")
        val afterSend = listOf(viewModel.event.first(), viewModel.event.first())
        viewModel.onHintDeleteConfirmed(hintId = "carpet")

        // Then
        assertEquals(expected = listOf("Regardez sous le tapis"), actual = sendHintUseCase.calls)
        assertEquals(expected = listOf(PlayEvent.HintSent, PlayEvent.ActionFinished), actual = afterSend)
        assertEquals(expected = listOf("carpet"), actual = deleteHintUseCase.calls)
        assertEquals(expected = PlayEvent.ActionFinished, actual = viewModel.event.first())
    }

    @Test
    fun `a hint without text is told under it until the text changes or the sheet opens again`() = playTest {
        // Given
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = true))

        // When
        viewModel.onHintSendClicked(text = "   ")
        val told = viewModel.uiState.value.hintTextError
        viewModel.onHintDraftEdited()
        val edited = viewModel.uiState.value.hintTextError
        viewModel.onHintSendClicked(text = "")
        viewModel.onHintImagePicked(jpeg = ByteArray(10))
        val captioned = viewModel.uiState.value.hintTextError
        viewModel.onHintImageRemoved()
        viewModel.onHintSendClicked(text = "")
        viewModel.onSendHintClicked()

        // Then
        assertEquals(expected = GameError.INVALID_HINT, actual = told)
        assertEquals(expected = null, actual = edited)
        assertEquals(expected = null, actual = captioned)
        assertEquals(expected = PlayEvent.HintSheetOpened, actual = viewModel.event.first())
        assertEquals(expected = null, actual = viewModel.uiState.value.hintTextError)
        assertEquals(expected = emptyList(), actual = sendHintUseCase.calls)
    }

    @Test
    fun `at the limit of hints the game master is told it rather than shown the sheet`() = playTest {
        // Given
        val viewModel = viewModel()
        val running = running(endsIn = 10.minutes, isMaster = true)
        watchGameUseCase.states.emit(running.copy(game = running.game.copy(hintLimit = 2, sentHintCount = 2)))
        watchPreparedHintsUseCase.preparedHints.emit(listOf(preparedHint(id = "carpet")))

        // When
        viewModel.onSendHintClicked()
        val written = viewModel.event.first()
        viewModel.onPreparedHintSendClicked(hintId = "carpet")
        val prepared = viewModel.event.first()

        // Then
        assertEquals(expected = PlayEvent.ShowError(error = GameError.HINT_LIMIT_REACHED), actual = written)
        assertEquals(expected = PlayEvent.ShowError(error = GameError.HINT_LIMIT_REACHED), actual = prepared)
        assertEquals(expected = emptyList(), actual = sendPreparedHintUseCase.calls)
    }

    @Test
    fun `the game master sends a picked image with its caption and its progress shows meanwhile`() = playTest {
        // Given
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = true))
        viewModel.onHintImagePicked(jpeg = ByteArray(10))
        sendImageHintUseCase.halfway = CompletableDeferred()

        // When: an image hint may have no caption
        viewModel.onHintSendClicked(text = "")
        val progressHalfway = viewModel.uiState.value.hintUploadProgress
        sendImageHintUseCase.halfway?.complete(Unit)
        val sent = viewModel.event.first()

        // Then
        assertEquals(expected = listOf(":10"), actual = sendImageHintUseCase.calls)
        assertEquals(expected = PlayEvent.HintSent, actual = sent)
        assertNull(viewModel.uiState.value.hintImage)
        assertNull(viewModel.uiState.value.hintUploadProgress)
        assertEquals(expected = 0.5f, actual = progressHalfway)
    }

    @Test
    fun `an image picked for a hint does not come back when its sheet opens again`() = playTest {
        // Given: an image picked, then its sheet closed without sending it
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = true))
        viewModel.onHintImagePicked(jpeg = ByteArray(10))

        // When
        viewModel.onHintSheetOpened()

        // Then
        assertNull(viewModel.uiState.value.hintImage)
    }

    @Test
    fun `the image of a hint is read once and one that failed is read again on demand`() = playTest {
        // Given
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = false))
        loadHintImageUseCase.failure = NetworkUnavailableException()

        // When
        watchHintsUseCase.hints.emit(listOf(hint(id = "photo", text = "", imagePath = "games/game/hints/photo.jpg"), hint(id = "carpet")))
        val failed = viewModel.uiState.value.failedHintImageIds
        loadHintImageUseCase.failure = null
        viewModel.onHintImageRetried(hintId = "photo")
        watchHintsUseCase.hints.emit(listOf(hint(id = "photo", text = "", imagePath = "games/game/hints/photo.jpg")))

        // Then
        assertEquals(expected = setOf("photo"), actual = failed)
        assertEquals(expected = listOf("games/game/hints/photo.jpg", "games/game/hints/photo.jpg"), actual = loadHintImageUseCase.calls)
        assertEquals(expected = setOf("photo"), actual = viewModel.uiState.value.hintImages.keys)
        assertTrue(viewModel.uiState.value.failedHintImageIds.isEmpty())
    }

    @Test
    fun `the game master sends a prepared hint in one gesture`() = playTest {
        // Given
        val masterViewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes, isMaster = true))
        watchPreparedHintsUseCase.preparedHints.emit(listOf(preparedHint(id = "carpet"), preparedHint(id = "photo", imagePath = "games/game/hints/photo.jpg")))

        // When
        masterViewModel.onPreparedHintSendClicked(hintId = "photo")

        // Then
        assertEquals(expected = listOf("carpet", "photo"), actual = masterViewModel.uiState.value.preparedHints?.map { hint -> hint.id })
        assertEquals(expected = listOf("photo"), actual = sendPreparedHintUseCase.calls)
        assertEquals(expected = PlayEvent.ActionFinished, actual = masterViewModel.event.first())
        assertEquals(expected = listOf("games/game/hints/photo.jpg"), actual = loadHintImageUseCase.calls)
        assertEquals(expected = listOf("game"), actual = watchPreparedHintsUseCase.calls)
    }

    @Test
    fun `the game master asks for a hint once its time comes then a few times more while it is not sent`() = playTest {
        // Given: 10 minutes of play in 2 seconds, out of 60
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        watchGameUseCase.states.emit(running(endsIn = 50.minutes + 2.seconds))
        watchPreparedHintsUseCase.preparedHints.emit(
            listOf(preparedHint(id = "carpet", trigger = HintTrigger.AfterPlay(minutes = 10)), preparedHint(id = "clock", trigger = HintTrigger.BeforeEnd(minutes = 5))),
        )

        // When
        advanceTimeBy(1_500)
        val callsBefore = sendDueHintsUseCase.calls.size
        advanceTimeBy(1_000)
        val callsAtItsTime = sendDueHintsUseCase.calls.size
        advanceTimeBy(1_000)
        val callsSoonAfter = sendDueHintsUseCase.calls.size
        advanceTimeBy(30_000)

        // Then
        assertEquals(expected = 0, actual = callsBefore)
        assertEquals(expected = 1, actual = callsAtItsTime)
        assertEquals(expected = 1, actual = callsSoonAfter)
        assertEquals(expected = 3, actual = sendDueHintsUseCase.calls.size)
    }

    @Test
    fun `a hint cancelled or held back by its mission solved is asked for by nobody`() = playTest {
        // Given: both past their time
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        watchGameUseCase.states.emit(running(endsIn = 4.minutes))
        watchMissionsUseCase.missions.emit(listOf(mission(id = "safe", state = MissionState.SOLVED)))
        watchPreparedHintsUseCase.preparedHints.emit(
            listOf(
                preparedHint(id = "clock", trigger = HintTrigger.BeforeEnd(minutes = 5), isTriggerCancelled = true),
                preparedHint(id = "carpet", trigger = HintTrigger.BeforeEnd(minutes = 5, unlessMissionId = "safe")),
            ),
        )

        // When
        advanceTimeBy(5_000)

        // Then
        assertTrue(sendDueHintsUseCase.calls.isEmpty())
        assertEquals(expected = setOf("safe"), actual = viewModel.uiState.value.solvedMissionIds)
    }

    @Test
    fun `the game master cancels the sending on its own of a hint`() = playTest {
        // Given
        val viewModel = viewModel()
        watchGameUseCase.states.emit(running(endsIn = 10.minutes))

        // When
        viewModel.onHintTriggerCancelConfirmed(hintId = "clock")

        // Then
        assertEquals(expected = listOf("clock"), actual = cancelHintTriggerUseCase.calls)
        assertEquals(expected = PlayEvent.ActionFinished, actual = viewModel.event.first())
    }

    @Test
    fun `a hint sent already and the app of a player ask for nothing`() = playTest {
        // Given
        val masterViewModel = viewModel()
        backgroundScope.launch { masterViewModel.uiState.collect {} }
        watchGameUseCase.states.emit(running(endsIn = 4.minutes))
        watchPreparedHintsUseCase.preparedHints.emit(listOf(preparedHint(id = "clock", isSent = true, trigger = HintTrigger.BeforeEnd(minutes = 5))))

        // When
        advanceTimeBy(5_000)
        watchGameUseCase.states.emit(running(endsIn = 4.minutes, isMaster = false))
        watchPreparedHintsUseCase.preparedHints.emit(listOf(preparedHint(id = "clock", trigger = HintTrigger.BeforeEnd(minutes = 5))))
        advanceTimeBy(5_000)

        // Then
        assertTrue(sendDueHintsUseCase.calls.isEmpty())
    }

    @Test
    fun `coming back to the screen estimates the clock again but its first showing does not`() = playTest {
        // Given
        val viewModel = viewModel()

        // When
        viewModel.onResumed()
        val callsAfterShowing = estimateServerClockOffsetUseCase.calls
        viewModel.onResumed()

        // Then
        assertEquals(expected = 1, actual = callsAfterShowing)
        assertEquals(expected = 2, actual = estimateServerClockOffsetUseCase.calls)
    }

    private companion object {
        const val START_MS = 1_000_000_000L
    }
}
