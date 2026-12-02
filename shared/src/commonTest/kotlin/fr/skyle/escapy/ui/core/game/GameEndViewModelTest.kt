package fr.skyle.escapy.ui.core.game

import fr.skyle.escapy.domain.model.GameState
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.fake.FakeWatchGameUseCase
import fr.skyle.escapy.fake.game
import fr.skyle.escapy.test.MainDispatcherTest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GameEndViewModelTest : MainDispatcherTest() {

    private val watchGameUseCase = FakeWatchGameUseCase()

    private fun state(status: GameStatus) = GameState.Available(game = game(isMaster = false, status = status), players = emptyList())

    @Test
    fun `an end while the screen is there is told once`() = runTest {
        // Given
        val viewModel = GameEndViewModel(gameId = "game", watchGameUseCase = watchGameUseCase)
        var ends = 0
        backgroundScope.launch { viewModel.ended.collect { ends++ } }
        runCurrent()
        watchGameUseCase.states.emit(state(GameStatus.RUNNING))

        // When
        watchGameUseCase.states.emit(state(GameStatus.FINISHED))
        watchGameUseCase.states.emit(state(GameStatus.FINISHED))
        runCurrent()

        // Then
        assertEquals(expected = 1, actual = ends)
    }

    @Test
    fun `a game already over when the screen opens tells nothing`() = runTest {
        // Given
        val viewModel = GameEndViewModel(gameId = "game", watchGameUseCase = watchGameUseCase)
        var ends = 0
        backgroundScope.launch { viewModel.ended.collect { ends++ } }
        runCurrent()

        // When
        watchGameUseCase.states.emit(state(GameStatus.FINISHED))
        runCurrent()

        // Then
        assertEquals(expected = 0, actual = ends)
    }

    @Test
    fun `an end seen in the background is told once the screen observes again`() = runTest {
        // Given: nobody observes, the screen in the background
        val viewModel = GameEndViewModel(gameId = "game", watchGameUseCase = watchGameUseCase)
        runCurrent()
        watchGameUseCase.states.emit(state(GameStatus.PAUSED))
        watchGameUseCase.states.emit(state(GameStatus.FINISHED))
        var ends = 0

        // When
        backgroundScope.launch { viewModel.ended.collect { ends++ } }
        runCurrent()

        // Then
        assertEquals(expected = 1, actual = ends)
    }
}
