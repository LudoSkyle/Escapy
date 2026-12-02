package fr.skyle.escapy.domain.usecase.game

import fr.skyle.escapy.data.exception.FunctionFailureException
import fr.skyle.escapy.domain.exception.GameNotStartedException
import fr.skyle.escapy.domain.fake.FakeGameRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class EndGameUseCaseImplTest {

    private val gameRepository = FakeGameRepository()

    private val useCase = EndGameUseCaseImpl(gameRepository = gameRepository)

    @Test
    fun `a victory reaches the server`() = runTest {
        // When
        useCase(gameId = "game", isWon = true)

        // Then
        assertEquals(expected = listOf("end:game:won"), actual = gameRepository.calls)
    }

    @Test
    fun `a defeat reaches the server`() = runTest {
        // When
        useCase(gameId = "game", isWon = false)

        // Then
        assertEquals(expected = listOf("end:game:lost"), actual = gameRepository.calls)
    }

    @Test
    fun `a game not started yet is told`() = runTest {
        // Given
        gameRepository.failure = FunctionFailureException(reason = "GAME_NOT_STARTED")

        // When Then
        assertFailsWith<GameNotStartedException> { useCase(gameId = "game", isWon = false) }
    }
}
