package fr.skyle.escapy.domain.usecase.hint

import fr.skyle.escapy.data.exception.FunctionFailureException
import fr.skyle.escapy.domain.exception.GameFinishedException
import fr.skyle.escapy.domain.fake.FakeHintRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CancelHintTriggerUseCaseImplTest {

    private val hintRepository = FakeHintRepository()

    private val cancelHintTriggerUseCase = CancelHintTriggerUseCaseImpl(hintRepository = hintRepository)

    @Test
    fun `the sending on its own of a hint is cancelled on the server`() = runTest {
        // When
        cancelHintTriggerUseCase(gameId = "game", hintId = "clock")

        // Then
        assertEquals(expected = listOf("cancelTrigger:clock"), actual = hintRepository.calls)
    }

    @Test
    fun `a game over is told as its exception`() = runTest {
        // Given
        hintRepository.failure = FunctionFailureException(reason = "GAME_FINISHED")

        // When Then
        assertFailsWith<GameFinishedException> { cancelHintTriggerUseCase(gameId = "game", hintId = "clock") }
    }
}
