package fr.skyle.escapy.ui.screen.home.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import fr.skyle.escapy.domain.model.GameLimits
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.domain.model.GameSummary
import fr.skyle.escapy.domain.model.Session
import fr.skyle.escapy.domain.usecase.game.JoinGameUseCase
import fr.skyle.escapy.domain.usecase.game.WatchMyGamesUseCase
import fr.skyle.escapy.domain.usecase.premium.WatchPremiumUseCase
import fr.skyle.escapy.domain.usecase.profile.WatchProfileUseCase
import fr.skyle.escapy.domain.usecase.session.WatchSessionUseCase
import fr.skyle.escapy.domain.validation.GameRules
import fr.skyle.escapy.ui.main.link.OpenedGameLinks
import fr.skyle.escapy.ui.core.error.GameError
import fr.skyle.escapy.ui.core.error.toGameError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The games of the user, live, and the way into a game: its code, or a new one. A user plays one game
 * at a time, and never while running one (docs/Produit/01_VISION_ET_VOCABULAIRE.md): the screen offers
 * only what they may do. The server checks it anyway.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val watchMyGamesUseCase: WatchMyGamesUseCase,
    private val joinGameUseCase: JoinGameUseCase,
    private val watchSessionUseCase: WatchSessionUseCase,
    private val watchProfileUseCase: WatchProfileUseCase,
    private val watchPremiumUseCase: WatchPremiumUseCase,
    private val openedGameLinks: OpenedGameLinks,
) : ViewModel() {

    // The code of a link of a game that opened the app, joined once the screen shows
    val openedJoinCode: StateFlow<String?> = openedGameLinks.joinCode

    // What the user does here; the games come from their own observation
    private val _uiState = MutableStateFlow(HomeUIState())

    // Raised by a retry, after a failed read: the games are observed again
    private val gamesReadAttempt = MutableStateFlow(0)

    /**
     * The games are observed only while the screen is shown, and read again when it shows again: the
     * Android SDK may leave a game the user just lost access to in an observation that stays open
     * meanwhile, until its next change (see docs/KMP/01_MODULE_DATA.md). A failed read is told, not
     * shown as no game. A finished game goes to the history of the user (ADR-0008).
     */
    private val games: StateFlow<HomeGames> = gamesReadAttempt
        .flatMapLatest {
            watchMyGamesUseCase()
                .map<List<GameSummary>, HomeGames> { games ->
                    HomeGames.Loaded(games = games.filter { game -> game.status != GameStatus.FINISHED })
                }
                .onStart { emit(HomeGames.Loading) }
                .catch { exception ->
                    Logger.e(throwable = exception) { "Failed to read the games" }
                    emit(HomeGames.Failed)
                }
        }
        .stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(), initialValue = HomeGames.Loading)

    // The name the screen welcomes the user by, and whether they are premium
    private val welcome: StateFlow<HomeWelcome> = watchSessionUseCase()
        .flatMapLatest { session ->
            if (session is Session.SignedIn) {
                combine(
                    watchProfileUseCase(userId = session.userId),
                    watchPremiumUseCase(userId = session.userId),
                ) { profile, premiumUntil ->
                    HomeWelcome(
                        username = profile?.username,
                        avatarId = profile?.avatarId,
                        isPremium = premiumUntil != null,
                    )
                }
            } else {
                flowOf(HomeWelcome())
            }
        }
        .catch { exception ->
            Logger.e(throwable = exception) { "Failed to read the profile" }
            emit(HomeWelcome())
        }
        .stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(), initialValue = HomeWelcome())

    val uiState: StateFlow<HomeUIState> = combine(_uiState, games, welcome) { uiState, games, welcome ->
        uiState.copy(
            games = games,
            username = welcome.username,
            avatarId = welcome.avatarId,
            isPremium = welcome.isPremium,
        )
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(), initialValue = HomeUIState())

    private val _event = Channel<HomeEvent>(Channel.BUFFERED)
    val event = _event.receiveAsFlow()

    fun onGamesRetryClicked() {
        gamesReadAttempt.update { attempt -> attempt + 1 }
    }

    fun onJoinCodeEdited() {
        _uiState.update { uiState ->
            uiState.copy(joinCodeError = null)
        }
    }

    /** The code of a link of a game that opened the app, shown in the field: its game is joined. */
    fun onOpenedLinkShown(code: String) {
        openedGameLinks.consume(code = code)
        onJoinClicked(code = code)
    }

    /**
     * The creation of a game, never refused by a disabled button: at the limit, a free user is shown
     * the premium, which runs more games, and a premium user is told why.
     */
    fun onCreateGameClicked() {
        val uiState = uiState.value
        viewModelScope.launch {
            val event = when {
                uiState.isPlaying -> HomeEvent.ShowError(error = GameError.ALREADY_PLAYING)
                !uiState.isGameLimitReached -> HomeEvent.OpenCreateGame
                uiState.isPremium -> HomeEvent.ShowError(error = GameError.TOO_MANY_GAMES)
                else -> HomeEvent.OpenPremium
            }
            _event.send(event)
        }
    }

    // The code being typed stays in the screen, where each key is shown at once: given on joining.
    // An incomplete code is told under the field rather than sent
    fun onJoinClicked(code: String) {
        if (_uiState.value.isJoining) return
        if (!GameRules.isJoinCodeComplete(code)) {
            _uiState.update { uiState ->
                uiState.copy(joinCodeError = GameError.INVALID_JOIN_CODE)
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { uiState ->
                uiState.copy(isJoining = true)
            }

            try {
                val gameId = joinGameUseCase(code = code)

                _event.send(HomeEvent.OpenGame(gameId = gameId))
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { "Failed to join a game" }

                val error = exception.toGameError()
                if (error.isAboutJoinCode) {
                    _uiState.update { uiState ->
                        uiState.copy(joinCodeError = error)
                    }
                } else {
                    _event.send(HomeEvent.ShowError(error = error))
                }
            } finally {
                _uiState.update { uiState ->
                    uiState.copy(isJoining = false)
                }
            }
        }
    }

    data class HomeUIState(
        val games: HomeGames = HomeGames.Loading,
        // Null until the profile is read
        val username: String? = null,
        val avatarId: Int? = null,
        val isPremium: Boolean = false,
        val joinCodeError: GameError? = null,
        val isJoining: Boolean = false,
    ) {
        // The games the user plays, one at most but for a game joined before the rule
        val playedGames: List<GameSummary>
            get() = (games as? HomeGames.Loaded)?.games.orEmpty().filter { game -> !game.isMaster }

        val masteredGames: List<GameSummary>
            get() = (games as? HomeGames.Loaded)?.games.orEmpty().filter { game -> game.isMaster }

        val isPlaying: Boolean
            get() = playedGames.isNotEmpty()

        // A game is joined by a user in no other game, played or run
        val canJoin: Boolean
            get() = games is HomeGames.Loaded && games.games.isEmpty()

        // A game is created by a user who plays none, up to their limit
        val canCreate: Boolean
            get() = games is HomeGames.Loaded && !isPlaying

        /**
         * The user runs as many unfinished games as they may (ADR-0007): told before the form, rather
         * than refused once filled in. The server checks it anyway.
         */
        val isGameLimitReached: Boolean
            get() = games is HomeGames.Loaded && masteredGames.size >= GameLimits.of(isPremium)
    }

    private data class HomeWelcome(
        val username: String? = null,
        val avatarId: Int? = null,
        val isPremium: Boolean = false,
    )

    sealed interface HomeGames {
        data object Loading : HomeGames
        data class Loaded(val games: List<GameSummary>) : HomeGames
        data object Failed : HomeGames
    }

    sealed interface HomeEvent {
        data class OpenGame(val gameId: String) : HomeEvent
        data class ShowError(val error: GameError) : HomeEvent
        data object OpenCreateGame : HomeEvent
        data object OpenPremium : HomeEvent
    }
}
