package fr.skyle.escapy.ui.screen.home

import fr.skyle.escapy.domain.exception.GameNotFoundException
import fr.skyle.escapy.domain.exception.NetworkUnavailableException
import fr.skyle.escapy.domain.model.GameLimits
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.domain.model.Profile
import fr.skyle.escapy.domain.model.Session
import fr.skyle.escapy.fake.FakeJoinGameUseCase
import fr.skyle.escapy.fake.FakeWatchMyGamesUseCase
import fr.skyle.escapy.fake.FakeWatchPremiumUseCase
import fr.skyle.escapy.fake.FakeWatchProfileUseCase
import fr.skyle.escapy.fake.FakeWatchSessionUseCase
import fr.skyle.escapy.fake.gameSummary
import fr.skyle.escapy.test.MainDispatcherTest
import fr.skyle.escapy.ui.main.link.OpenedGameLinks
import fr.skyle.escapy.ui.core.error.GameError
import fr.skyle.escapy.ui.screen.home.ui.HomeViewModel
import fr.skyle.escapy.ui.screen.home.ui.HomeViewModel.HomeEvent
import fr.skyle.escapy.ui.screen.home.ui.HomeViewModel.HomeGames
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest : MainDispatcherTest() {

    private val watchMyGamesUseCase = FakeWatchMyGamesUseCase()
    private val joinGameUseCase = FakeJoinGameUseCase()
    private val watchSessionUseCase = FakeWatchSessionUseCase()
    private val watchProfileUseCase = FakeWatchProfileUseCase()
    private val watchPremiumUseCase = FakeWatchPremiumUseCase()

    private val openedGameLinks = OpenedGameLinks()
    private val viewModel = HomeViewModel(
        watchMyGamesUseCase = watchMyGamesUseCase,
        joinGameUseCase = joinGameUseCase,
        watchSessionUseCase = watchSessionUseCase,
        watchProfileUseCase = watchProfileUseCase,
        watchPremiumUseCase = watchPremiumUseCase,
        openedGameLinks = openedGameLinks,
    )

    @Test
    fun `the name and the avatar of the user are shown once their profile is read`() = runTest {
        // Given
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        val beforeProfile = viewModel.uiState.value.username

        // When
        watchSessionUseCase.sessions.emit(Session.SignedIn(userId = "player", isGuest = true))
        watchProfileUseCase.profiles.emit(Profile(username = "Player_ABC234", avatarId = 7))

        // Then
        assertNull(beforeProfile)
        assertEquals(expected = "Player_ABC234", actual = viewModel.uiState.value.username)
        assertEquals(expected = 7, actual = viewModel.uiState.value.avatarId)
    }

    @Test
    fun `a premium member is shown as premium and no longer once it is over`() = runTest {
        // Given
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        watchSessionUseCase.sessions.emit(Session.SignedIn(userId = "member", isGuest = false, email = "member@escapy.app", hasPassword = true))
        watchProfileUseCase.profiles.emit(Profile(username = "Player_ABC234", avatarId = 7))
        val before = viewModel.uiState.value.isPremium

        // When
        watchPremiumUseCase.premiumUntil.value = Instant.parse("2027-01-07T10:00:00Z")
        val during = viewModel.uiState.value.isPremium
        watchPremiumUseCase.premiumUntil.value = null

        // Then
        assertEquals(expected = listOf(false, true, false), actual = listOf(before, during, viewModel.uiState.value.isPremium))
    }

    @Test
    fun `a free game master running a game reaches the limit while a finished game or a joined one does not count`() = runTest {
        // Given
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        // When
        watchMyGamesUseCase.games.emit(
            listOf(gameSummary(isMaster = true, status = GameStatus.FINISHED), gameSummary(isMaster = false, status = GameStatus.RUNNING)),
        )
        val withoutGameRun = viewModel.uiState.value.isGameLimitReached
        watchMyGamesUseCase.games.emit(listOf(gameSummary(isMaster = true, status = GameStatus.PAUSED)))

        // Then
        assertEquals(expected = false, actual = withoutGameRun)
        assertTrue(viewModel.uiState.value.isGameLimitReached)
    }

    @Test
    fun `a premium game master runs more games before the limit`() = runTest {
        // Given
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        watchSessionUseCase.sessions.emit(Session.SignedIn(userId = "member", isGuest = false, email = "member@escapy.app", hasPassword = true))
        watchProfileUseCase.profiles.emit(Profile(username = "Player_ABC234", avatarId = 7))
        watchPremiumUseCase.premiumUntil.value = Instant.parse("2027-01-07T10:00:00Z")

        // When
        watchMyGamesUseCase.games.emit(listOf(gameSummary(isMaster = true)))
        val withOneGame = viewModel.uiState.value.isGameLimitReached
        watchMyGamesUseCase.games.emit(List(GameLimits.PREMIUM) { gameSummary(isMaster = true) })

        // Then
        assertEquals(expected = false, actual = withOneGame)
        assertTrue(viewModel.uiState.value.isGameLimitReached)
    }

    @Test
    fun `a finished game leaves the home screen for the history`() = runTest {
        // Given
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        // When
        watchMyGamesUseCase.games.emit(
            listOf(
                gameSummary(isMaster = true, status = GameStatus.RUNNING, gameId = "running"),
                gameSummary(isMaster = true, status = GameStatus.FINISHED, gameId = "finished"),
            ),
        )

        // Then
        assertEquals(
            expected = HomeGames.Loaded(games = listOf(gameSummary(isMaster = true, status = GameStatus.RUNNING, gameId = "running"))),
            actual = viewModel.uiState.value.games,
        )
    }

    @Test
    fun `the games of the user are shown once read`() = runTest {
        // Given
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        val loading = viewModel.uiState.value.games

        // When
        watchMyGamesUseCase.games.emit(listOf(gameSummary(isMaster = true)))

        // Then
        assertEquals(expected = HomeGames.Loading, actual = loading)
        assertEquals(
            expected = HomeGames.Loaded(games = listOf(gameSummary(isMaster = true))),
            actual = viewModel.uiState.value.games,
        )
    }

    @Test
    fun `a failed read of the games is told and not shown as no game`() = runTest {
        // Given
        watchMyGamesUseCase.failure = IllegalStateException("Denied")

        // When
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        // Then
        assertEquals(expected = HomeGames.Failed, actual = viewModel.uiState.value.games)
    }

    @Test
    fun `the games are read again on a retry`() = runTest {
        // Given
        watchMyGamesUseCase.failure = IllegalStateException("Denied")
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        watchMyGamesUseCase.failure = null

        // When
        viewModel.onGamesRetryClicked()
        val whileReading = viewModel.uiState.value.games
        watchMyGamesUseCase.games.emit(listOf(gameSummary(isMaster = false)))

        // Then
        assertEquals(expected = HomeGames.Loading, actual = whileReading)
        assertEquals(
            expected = HomeGames.Loaded(games = listOf(gameSummary(isMaster = false))),
            actual = viewModel.uiState.value.games,
        )
    }

    @Test
    fun `the games are observed only while the screen is shown`() = runTest {
        // Given
        val before = watchMyGamesUseCase.games.subscriptionCount.value

        // When
        val shown = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        val whileShown = watchMyGamesUseCase.games.subscriptionCount.value
        shown.cancel()

        // Then
        assertEquals(expected = 0, actual = before)
        assertEquals(expected = 1, actual = whileShown)
        assertEquals(expected = 0, actual = watchMyGamesUseCase.games.subscriptionCount.value)
    }

    @Test
    fun `a joined game opens`() = runTest {
        // When
        viewModel.onJoinClicked(code = "ABC234")

        // Then
        assertEquals(expected = listOf("ABC234"), actual = joinGameUseCase.calls)
        assertEquals(expected = HomeEvent.OpenGame(gameId = "game"), actual = viewModel.event.first())
    }

    @Test
    fun `the link of a game that opened the app is joined once shown and then done with`() = runTest {
        // Given
        openedGameLinks.open(url = "https://escapy-6bbda.web.app/join/ABC234")
        val opened = viewModel.openedJoinCode.value

        // When
        viewModel.onOpenedLinkShown(code = "ABC234")

        // Then
        assertEquals(expected = "ABC234", actual = opened)
        assertEquals(expected = listOf("ABC234"), actual = joinGameUseCase.calls)
        assertEquals(expected = HomeEvent.OpenGame(gameId = "game"), actual = viewModel.event.first())
        assertEquals(expected = null, actual = viewModel.openedJoinCode.value)
    }

    @Test
    fun `an incomplete code is told under the field and not sent`() = runTest {
        // Given
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        // When
        viewModel.onJoinClicked(code = "ABC23")

        // Then
        assertTrue(joinGameUseCase.calls.isEmpty())
        assertEquals(expected = GameError.INVALID_JOIN_CODE, actual = viewModel.uiState.value.joinCodeError)
    }

    @Test
    fun `a user in no game may join a game or create one`() = runTest {
        // Given
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        val whileLoading = viewModel.uiState.value.canJoin to viewModel.uiState.value.canCreate

        // When
        watchMyGamesUseCase.games.emit(listOf(gameSummary(isMaster = false, status = GameStatus.FINISHED)))

        // Then
        assertEquals(expected = false to false, actual = whileLoading)
        assertEquals(expected = true to true, actual = viewModel.uiState.value.canJoin to viewModel.uiState.value.canCreate)
    }

    @Test
    fun `a player is shown their game and may neither join nor create another`() = runTest {
        // Given
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        // When
        watchMyGamesUseCase.games.emit(listOf(gameSummary(isMaster = false, status = GameStatus.RUNNING, gameId = "played")))

        // Then
        val uiState = viewModel.uiState.value
        assertEquals(expected = listOf("played"), actual = uiState.playedGames.map { game -> game.gameId })
        assertEquals(expected = false to false, actual = uiState.canJoin to uiState.canCreate)
    }

    @Test
    fun `a game master is shown the games they run and may create but not join`() = runTest {
        // Given
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        // When
        watchMyGamesUseCase.games.emit(listOf(gameSummary(isMaster = true, gameId = "run")))

        // Then
        val uiState = viewModel.uiState.value
        assertEquals(expected = listOf("run"), actual = uiState.masteredGames.map { game -> game.gameId })
        assertEquals(expected = false to true, actual = uiState.canJoin to uiState.canCreate)
    }

    @Test
    fun `a game master under their limit opens the creation of a game`() = runTest {
        // Given
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        watchMyGamesUseCase.games.emit(emptyList())

        // When
        viewModel.onCreateGameClicked()

        // Then
        assertEquals(expected = HomeEvent.OpenCreateGame, actual = viewModel.event.first())
    }

    @Test
    fun `a free game master at the limit is shown the premium`() = runTest {
        // Given
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        watchMyGamesUseCase.games.emit(List(GameLimits.FREE) { gameSummary(isMaster = true) })

        // When
        viewModel.onCreateGameClicked()

        // Then
        assertEquals(expected = HomeEvent.OpenPremium, actual = viewModel.event.first())
    }

    @Test
    fun `a premium game master at the limit is told so`() = runTest {
        // Given
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        watchSessionUseCase.sessions.emit(Session.SignedIn(userId = "member", isGuest = false, email = "member@escapy.app", hasPassword = true))
        watchProfileUseCase.profiles.emit(Profile(username = "Player_ABC234", avatarId = 7))
        watchPremiumUseCase.premiumUntil.value = Instant.parse("2027-01-07T10:00:00Z")
        watchMyGamesUseCase.games.emit(List(GameLimits.PREMIUM) { gameSummary(isMaster = true) })

        // When
        viewModel.onCreateGameClicked()

        // Then
        assertEquals(expected = HomeEvent.ShowError(error = GameError.TOO_MANY_GAMES), actual = viewModel.event.first())
    }

    @Test
    fun `a player who asks to create a game is told they already play one`() = runTest {
        // Given
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        watchMyGamesUseCase.games.emit(listOf(gameSummary(isMaster = false, status = GameStatus.RUNNING)))

        // When
        viewModel.onCreateGameClicked()

        // Then
        assertEquals(expected = HomeEvent.ShowError(error = GameError.ALREADY_PLAYING), actual = viewModel.event.first())
    }

    @Test
    fun `an unknown code is told under the field until it changes`() = runTest {
        // Given
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        joinGameUseCase.failure = GameNotFoundException()

        // When
        viewModel.onJoinClicked(code = "ABC234")
        val error = viewModel.uiState.value.joinCodeError
        viewModel.onJoinCodeEdited()

        // Then
        assertEquals(expected = GameError.GAME_NOT_FOUND, actual = error)
        assertNull(viewModel.uiState.value.joinCodeError)
    }

    @Test
    fun `a network failure is told in a message`() = runTest {
        // Given
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        joinGameUseCase.failure = NetworkUnavailableException()

        // When
        viewModel.onJoinClicked(code = "ABC234")

        // Then
        assertEquals(expected = HomeEvent.ShowError(error = GameError.NETWORK), actual = viewModel.event.first())
        assertNull(viewModel.uiState.value.joinCodeError)
    }
}
