package fr.skyle.escapy.domain.usecase.hint

import fr.skyle.escapy.data.exception.FunctionFailureException
import fr.skyle.escapy.domain.exception.NotGameMasterException
import fr.skyle.escapy.domain.fake.FakeHintRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SendDueHintsUseCaseImplTest {

    private val hintRepository = FakeHintRepository()

    private val sendDueHintsUseCase = SendDueHintsUseCaseImpl(hintRepository = hintRepository)

    @Test
    fun `the server is asked for the hints come and tells which it sent`() = runTest {
        // Given
        hintRepository.dueHintIds = listOf("carpet")

        // When
        val sent = sendDueHintsUseCase(gameId = "game")

        // Then
        assertEquals(expected = listOf("carpet"), actual = sent)
        assertEquals(expected = listOf("sendDue:game"), actual = hintRepository.calls)
    }

    @Test
    fun `a refusal of the server is told as its exception`() = runTest {
        // Given
        hintRepository.failure = FunctionFailureException(reason = "NOT_GAME_MASTER")

        // When Then
        assertFailsWith<NotGameMasterException> { sendDueHintsUseCase(gameId = "game") }
    }
}
