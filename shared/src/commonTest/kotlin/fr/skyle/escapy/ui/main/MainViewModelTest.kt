package fr.skyle.escapy.ui.main

import kotlin.test.assertTrue
import kotlin.test.assertFalse
import fr.skyle.escapy.fake.FakeIsSessionRevokedUseCase
import fr.skyle.escapy.domain.model.Profile
import fr.skyle.escapy.domain.model.Session
import fr.skyle.escapy.fake.FakeEnsureProfileUseCase
import fr.skyle.escapy.fake.FakeSignOutUseCase
import fr.skyle.escapy.fake.FakeWatchProfileUseCase
import fr.skyle.escapy.fake.FakeWatchSessionUseCase
import fr.skyle.escapy.test.MainDispatcherTest
import fr.skyle.escapy.ui.main.MainViewModel.MainUIState
import fr.skyle.escapy.ui.main.link.OpenedGameLinks
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class MainViewModelTest : MainDispatcherTest() {

    private val watchSessionUseCase = FakeWatchSessionUseCase()
    private val watchProfileUseCase = FakeWatchProfileUseCase()
    private val ensureProfileUseCase = FakeEnsureProfileUseCase()
    private val signOutUseCase = FakeSignOutUseCase()
    private val isSessionRevokedUseCase = FakeIsSessionRevokedUseCase()

    private val openedGameLinks = OpenedGameLinks()
    private val viewModel = MainViewModel(
        watchSessionUseCase = watchSessionUseCase,
        watchProfileUseCase = watchProfileUseCase,
        ensureProfileUseCase = ensureProfileUseCase,
        signOutUseCase = signOutUseCase,
        isSessionRevokedUseCase = isSessionRevokedUseCase,
        openedGameLinks = openedGameLinks,
    )

    private val profile = Profile(
        username = "Player_ABC234",
        avatarId = 7,
    )

    @Test
    fun `the app waits for the first session`() {
        assertEquals(
            expected = MainUIState.Loading,
            actual = viewModel.uiState.value,
        )
    }

    @Test
    fun `without a session the app is signed out`() = runTest {
        // When
        watchSessionUseCase.sessions.emit(Session.SignedOut)

        // Then
        assertEquals(
            expected = MainUIState.SignedOut,
            actual = viewModel.uiState.value,
        )
    }

    @Test
    fun `a session with its profile in the cache is signed in without calling the server`() = runTest {
        // When
        watchSessionUseCase.sessions.emit(Session.SignedIn(userId = "user", isGuest = false))
        val waiting = viewModel.uiState.value
        watchProfileUseCase.profiles.emit(profile)

        // Then
        assertEquals(
            expected = MainUIState.Loading,
            actual = waiting,
        )
        assertEquals(
            expected = MainUIState.SignedIn,
            actual = viewModel.uiState.value,
        )
        assertEquals(
            expected = emptyList(),
            actual = ensureProfileUseCase.calls,
        )
    }

    @Test
    fun `a session the server refuses at the launch ends and is told`() = runTest {
        // Given
        isSessionRevokedUseCase.isRevoked = true

        // When
        watchSessionUseCase.sessions.emit(Session.SignedIn(userId = "user", isGuest = true))

        // Then
        assertEquals(expected = listOf("signOut"), actual = signOutUseCase.calls)
        assertTrue(viewModel.isSessionExpired.value)
        viewModel.onSessionExpiredShown()
        assertFalse(viewModel.isSessionExpired.value)
    }

    @Test
    fun `a session the server accepts at the launch stays and a sign-in is not checked`() = runTest {
        // When: the launch, then a sign-out and a sign-in
        watchSessionUseCase.sessions.emit(Session.SignedIn(userId = "user", isGuest = true))
        watchSessionUseCase.sessions.emit(Session.SignedOut)
        watchSessionUseCase.sessions.emit(Session.SignedIn(userId = "other", isGuest = true))

        // Then
        assertEquals(expected = 1, actual = isSessionRevokedUseCase.checks)
        assertEquals(expected = emptyList(), actual = signOutUseCase.calls)
        assertFalse(viewModel.isSessionExpired.value)
    }

    @Test
    fun `a sign-in keeps its screen while the profile is created`() = runTest {
        // Given
        watchSessionUseCase.sessions.emit(Session.SignedOut)

        // When
        watchSessionUseCase.sessions.emit(Session.SignedIn(userId = "user", isGuest = true))
        val creating = viewModel.uiState.value
        watchProfileUseCase.profiles.emit(null)
        val stillCreating = viewModel.uiState.value
        watchProfileUseCase.profiles.emit(profile)

        // Then
        assertEquals(expected = MainUIState.SignedOut, actual = creating)
        assertEquals(expected = MainUIState.SignedOut, actual = stillCreating)
        assertEquals(expected = MainUIState.SignedIn, actual = viewModel.uiState.value)
    }

    @Test
    fun `a missing profile is created once then the app is signed in`() = runTest {
        // Given
        watchSessionUseCase.sessions.emit(Session.SignedIn(userId = "user", isGuest = true))

        // When
        watchProfileUseCase.profiles.emit(null)
        watchProfileUseCase.profiles.emit(null)
        watchProfileUseCase.profiles.emit(profile)

        // Then
        assertEquals(
            expected = listOf("ensure"),
            actual = ensureProfileUseCase.calls,
        )
        assertEquals(
            expected = MainUIState.SignedIn,
            actual = viewModel.uiState.value,
        )
    }

    @Test
    fun `a profile deleted after it was read is not created again`() = runTest {
        // Given
        watchSessionUseCase.sessions.emit(Session.SignedIn(userId = "user", isGuest = false))
        watchProfileUseCase.profiles.emit(profile)

        // When
        watchProfileUseCase.profiles.emit(null)

        // Then
        assertEquals(
            expected = emptyList(),
            actual = ensureProfileUseCase.calls,
        )
        assertEquals(
            expected = MainUIState.SignedIn,
            actual = viewModel.uiState.value,
        )
    }

    @Test
    fun `a profile that cannot be created makes it unavailable until a retry`() = runTest {
        // Given
        ensureProfileUseCase.failure = IllegalStateException("No network")
        watchSessionUseCase.sessions.emit(Session.SignedIn(userId = "user", isGuest = false))
        watchProfileUseCase.profiles.emit(null)
        val unavailable = viewModel.uiState.value

        // When
        ensureProfileUseCase.failure = null
        viewModel.onRetryClicked()
        watchSessionUseCase.sessions.emit(Session.SignedIn(userId = "user", isGuest = false))
        watchProfileUseCase.profiles.emit(null)
        watchProfileUseCase.profiles.emit(profile)

        // Then
        assertEquals(
            expected = MainUIState.ProfileUnavailable,
            actual = unavailable,
        )
        assertEquals(
            expected = listOf("ensure", "ensure"),
            actual = ensureProfileUseCase.calls,
        )
        assertEquals(
            expected = MainUIState.SignedIn,
            actual = viewModel.uiState.value,
        )
    }

    @Test
    fun `a session that cannot be read is signed out`() = runTest {
        // Given
        watchSessionUseCase.failure = IllegalStateException("No session")

        // When
        val failingViewModel = MainViewModel(
            watchSessionUseCase = watchSessionUseCase,
            watchProfileUseCase = watchProfileUseCase,
            ensureProfileUseCase = ensureProfileUseCase,
            signOutUseCase = signOutUseCase,
            isSessionRevokedUseCase = isSessionRevokedUseCase,
            openedGameLinks = openedGameLinks,
        )

        // Then
        assertEquals(
            expected = MainUIState.SignedOut,
            actual = failingViewModel.uiState.value,
        )
    }

    @Test
    fun `the user can sign out from an unavailable profile`() = runTest {
        // When
        viewModel.onSignOutClicked()

        // Then
        assertEquals(
            expected = listOf("signOut"),
            actual = signOutUseCase.calls,
        )
    }

    @Test
    fun `a link of a game that opened the app is told until it is joined`() = runTest {
        // Given
        val before = viewModel.hasOpenedGameLink.value

        // When
        openedGameLinks.open(url = "escapy://join/ABC234")
        val opened = viewModel.hasOpenedGameLink.value
        openedGameLinks.consume(code = "ABC234")

        // Then
        assertFalse(before)
        assertTrue(opened)
        assertFalse(viewModel.hasOpenedGameLink.value)
    }
}
