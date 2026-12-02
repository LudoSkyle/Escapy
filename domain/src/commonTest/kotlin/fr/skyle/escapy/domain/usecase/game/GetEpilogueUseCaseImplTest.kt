package fr.skyle.escapy.domain.usecase.game

import fr.skyle.escapy.data.exception.AccessDeniedException
import fr.skyle.escapy.data.model.StoredEpilogue
import fr.skyle.escapy.domain.fake.FakeGameRepository
import fr.skyle.escapy.domain.model.GameResult
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GetEpilogueUseCaseImplTest {

    private val gameRepository = FakeGameRepository()

    private val useCase = GetEpilogueUseCaseImpl(gameRepository = gameRepository)

    @Test
    fun `a victory tells the epilogue of a victory and a time up or a defeat the other`() = runTest {
        // Given
        gameRepository.epilogue = flowOf(StoredEpilogue(won = " Le jour se lève. ", lost = "La nuit tombe."))

        // When
        val won = useCase(gameId = "game", result = GameResult.WON)
        val timeUp = useCase(gameId = "game", result = GameResult.TIME_UP)
        val lost = useCase(gameId = "game", result = GameResult.LOST)

        // Then
        assertEquals(expected = "Le jour se lève.", actual = won)
        assertEquals(expected = "La nuit tombe.", actual = timeUp)
        assertEquals(expected = "La nuit tombe.", actual = lost)
        assertEquals(expected = "watchEpilogue:game", actual = gameRepository.calls.first())
    }

    @Test
    fun `an empty epilogue or a game without or a refusal tell none`() = runTest {
        // Given
        gameRepository.epilogue = flowOf(StoredEpilogue(won = "Le jour se lève.", lost = "  "))
        val empty = useCase(gameId = "game", result = GameResult.LOST)
        gameRepository.epilogue = flowOf(null)
        val none = useCase(gameId = "game", result = GameResult.WON)
        gameRepository.epilogue = flow { throw AccessDeniedException() }

        // When
        val refused = useCase(gameId = "game", result = GameResult.WON)

        // Then
        assertNull(empty)
        assertNull(none)
        assertNull(refused)
    }
}
