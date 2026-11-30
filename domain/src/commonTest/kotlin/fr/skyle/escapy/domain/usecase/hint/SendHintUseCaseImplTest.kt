package fr.skyle.escapy.domain.usecase.hint

import fr.skyle.escapy.data.exception.FunctionFailureException
import fr.skyle.escapy.domain.exception.InvalidHintException
import fr.skyle.escapy.domain.exception.TooManyHintsException
import fr.skyle.escapy.domain.fake.FakeHintRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SendHintUseCaseImplTest {

    private val hintRepository = FakeHintRepository()

    private val sendHintUseCase = SendHintUseCaseImpl(hintRepository = hintRepository)

    @Test
    fun `a hint gets an id and is sent trimmed`() = runTest {
        // When
        val hintId = sendHintUseCase(gameId = "game", text = "  Regardez sous le tapis \n")

        // Then
        assertTrue(hintId.matches(Regex("[A-Za-z0-9]{20}")))
        assertEquals(expected = listOf("send:$hintId:Regardez sous le tapis:false"), actual = hintRepository.calls)
    }

    @Test
    fun `an empty hint is refused before reaching the server and a game full of hints is told`() = runTest {
        // When Then
        assertFailsWith<InvalidHintException> { sendHintUseCase(gameId = "game", text = "   ") }
        assertTrue(hintRepository.calls.isEmpty())
        hintRepository.failure = FunctionFailureException(reason = "TOO_MANY_HINTS")
        assertFailsWith<TooManyHintsException> { sendHintUseCase(gameId = "game", text = "Encore") }
    }
}
