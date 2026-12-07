package fr.skyle.escapy.ui.screen.history

import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.fake.FakeWatchMyGamesUseCase
import fr.skyle.escapy.fake.gameSummary
import fr.skyle.escapy.test.MainDispatcherTest
import fr.skyle.escapy.ui.screen.history.ui.HistoryViewModel
import fr.skyle.escapy.ui.screen.history.ui.HistoryViewModel.HistoryUIState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest : MainDispatcherTest() {

    private val watchMyGamesUseCase = FakeWatchMyGamesUseCase()

    private val viewModel = HistoryViewModel(watchMyGamesUseCase = watchMyGamesUseCase)

    @Test
    fun `the finished games show the last ended first and a game ended before its end was kept last`() = runTest {
        // Given
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        val loading = viewModel.uiState.value
        val older = gameSummary(isMaster = true, status = GameStatus.FINISHED, gameId = "older", finishedAt = Instant.parse("2026-12-03T21:00:00Z"))
        val newer = gameSummary(isMaster = false, status = GameStatus.FINISHED, gameId = "newer", finishedAt = Instant.parse("2026-12-10T21:00:00Z"))
        val unknown = gameSummary(isMaster = true, status = GameStatus.FINISHED, gameId = "unknown")

        // When
        watchMyGamesUseCase.games.emit(listOf(unknown, older, gameSummary(isMaster = true, status = GameStatus.RUNNING, gameId = "running"), newer))

        // Then
        assertEquals(expected = HistoryUIState.Loading, actual = loading)
        assertEquals(expected = HistoryUIState.Loaded(games = listOf(newer, older, unknown)), actual = viewModel.uiState.value)
    }

    @Test
    fun `a failed read is told then read again on a retry`() = runTest {
        // Given
        watchMyGamesUseCase.failure = IllegalStateException("Denied")
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        val failed = viewModel.uiState.value
        watchMyGamesUseCase.failure = null

        // When
        viewModel.onRetryClicked()
        watchMyGamesUseCase.games.emit(emptyList())

        // Then
        assertEquals(expected = HistoryUIState.Failed, actual = failed)
        assertEquals(expected = HistoryUIState.Loaded(games = emptyList()), actual = viewModel.uiState.value)
    }
}
