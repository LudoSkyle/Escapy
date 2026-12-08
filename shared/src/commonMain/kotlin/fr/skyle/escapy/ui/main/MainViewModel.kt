package fr.skyle.escapy.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import fr.skyle.escapy.domain.model.Session
import fr.skyle.escapy.domain.usecase.auth.SignOutUseCase
import fr.skyle.escapy.domain.usecase.profile.EnsureProfileUseCase
import fr.skyle.escapy.domain.usecase.profile.WatchProfileUseCase
import fr.skyle.escapy.domain.usecase.session.IsSessionRevokedUseCase
import fr.skyle.escapy.domain.usecase.session.WatchSessionUseCase
import fr.skyle.escapy.ui.main.link.OpenedGameLinks
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The state of the whole app. A session opens the screens of a signed-in user once its profile
 * exists: read from the cache of Firestore, or created by the server the first time. A profile
 * that disappears once read is never created again: its account is being deleted. A sign-in keeps
 * its screen meanwhile, its button in progress, rather than a screen of its own.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val watchSessionUseCase: WatchSessionUseCase,
    private val watchProfileUseCase: WatchProfileUseCase,
    private val ensureProfileUseCase: EnsureProfileUseCase,
    private val signOutUseCase: SignOutUseCase,
    private val isSessionRevokedUseCase: IsSessionRevokedUseCase,
    openedGameLinks: OpenedGameLinks,
) : ViewModel() {

    private val _uiState = MutableStateFlow<MainUIState>(MainUIState.Loading)
    val uiState: StateFlow<MainUIState> = _uiState.asStateFlow()

    // Incremented to read the profile again after a failure
    private val attempt = MutableStateFlow(0)

    // A session the server refused at the launch, ended: the welcome screen tells it once
    private val _isSessionExpired = MutableStateFlow(false)
    val isSessionExpired: StateFlow<Boolean> = _isSessionExpired.asStateFlow()

    // The link of a game that opened the app, until the home screen joins it
    val hasOpenedGameLink: StateFlow<Boolean> = openedGameLinks.joinCode
        .map { joinCode -> joinCode != null }
        .stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = false)

    // The session kept on the device is checked once, at the launch: a sign-in made here is fresh
    private var isLaunchSessionChecked = false

    init {
        viewModelScope.launch {
            attempt
                .flatMapLatest { watchSessionUseCase() }
                .flatMapLatest { session ->
                    when (session) {
                        Session.SignedOut -> {
                            isLaunchSessionChecked = true
                            flowOf(MainUIState.SignedOut)
                        }
                        // Signing in: the screen of the sign-in stays while the profile is read or created
                        is Session.SignedIn -> {
                            checkLaunchSession()
                            profileState(
                                userId = session.userId,
                                waiting = if (_uiState.value == MainUIState.SignedOut) MainUIState.SignedOut else MainUIState.Loading,
                            )
                        }
                    }
                }
                // A session that cannot be read is no session: the user signs in again
                .catch { exception ->
                    Logger.e(throwable = exception) { "Failed to read the session" }

                    emit(MainUIState.SignedOut)
                }
                .collect { state ->
                    _uiState.update { state }
                }
        }
    }

    // [waiting] shows until the profile is there: the launch screen at the start, the sign-in screen
    // after a sign-in
    private fun profileState(userId: String, waiting: MainUIState): Flow<MainUIState> =
        channelFlow {
            send(waiting)
            var isEnsureRequested = false
            var isProfileRead = false
            try {
                watchProfileUseCase(userId = userId).collect { profile ->
                    when {
                        profile != null -> {
                            isProfileRead = true
                            send(MainUIState.SignedIn)
                        }
                        // Gone after it was read: the account is being deleted, the session ends next
                        isProfileRead -> Unit
                        // Missing the first time only: the server creates it, and the listener sees it
                        !isEnsureRequested -> {
                            isEnsureRequested = true
                            ensureProfileUseCase()
                        }
                    }
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.e(throwable = exception) { "Failed to read or create the profile" }

                send(MainUIState.ProfileUnavailable)
            }
        }

    /**
     * The session kept on the device, at the launch: the account may have been deleted or disabled
     * elsewhere, or its token refused (an emulator restarted). Firebase does not always end it then,
     * and the app would show what its cache holds, every action failing. It is ended, and told.
     */
    private fun checkLaunchSession() {
        if (isLaunchSessionChecked) return
        isLaunchSessionChecked = true
        viewModelScope.launch {
            if (isSessionRevokedUseCase()) {
                Logger.w { "The session kept on the device is refused: signed out" }
                _isSessionExpired.value = true
                onSignOutClicked()
            }
        }
    }

    fun onSessionExpiredShown() {
        _isSessionExpired.value = false
    }

    fun onRetryClicked() {
        attempt.update { value -> value + 1 }
    }

    fun onSignOutClicked() {
        viewModelScope.launch {
            try {
                signOutUseCase()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.e(throwable = exception) { "Failed to sign out" }
            }
        }
    }

    sealed interface MainUIState {

        data object Loading : MainUIState

        data object SignedOut : MainUIState

        data object SignedIn : MainUIState

        /** Signed in, but the profile could not be read nor created: retry, or sign out. */
        data object ProfileUnavailable : MainUIState
    }
}
