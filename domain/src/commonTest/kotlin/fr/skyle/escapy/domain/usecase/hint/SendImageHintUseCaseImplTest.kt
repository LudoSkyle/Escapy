package fr.skyle.escapy.domain.usecase.hint

import fr.skyle.escapy.data.exception.FunctionFailureException
import fr.skyle.escapy.data.exception.StorageFailureException
import fr.skyle.escapy.domain.exception.HintImageFailedException
import fr.skyle.escapy.domain.exception.InvalidHintException
import fr.skyle.escapy.domain.exception.TooManyHintsException
import fr.skyle.escapy.domain.fake.FakeHintRepository
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SendImageHintUseCaseImplTest {

    private val hintRepository = FakeHintRepository()

    private val sendImageHintUseCase = SendImageHintUseCaseImpl(hintRepository = hintRepository)

    private val jpeg = ByteArray(10)

    @Test
    fun `an image hint is reserved then its image sent with its progress then the hint sent`() = runTest {
        // When
        val progress = sendImageHintUseCase(gameId = "game", caption = " Le tableau ", jpeg = jpeg).toList()

        // Then
        val hintId = hintRepository.calls.first().removePrefix("reserve:")
        assertEquals(expected = listOf(null, 0.5f, 1f), actual = progress)
        assertEquals(
            expected = listOf("reserve:$hintId", "upload:$hintId:10", "send:$hintId:Le tableau:true"),
            actual = hintRepository.calls,
        )
    }

    @Test
    fun `an image too large or empty is refused before any call`() = runTest {
        // When Then
        assertFailsWith<InvalidHintException> { sendImageHintUseCase(gameId = "game", caption = "", jpeg = ByteArray(0)).toList() }
        assertFailsWith<InvalidHintException> {
            sendImageHintUseCase(gameId = "game", caption = "", jpeg = ByteArray(3 * 1024 * 1024 + 1)).toList()
        }
        assertTrue(hintRepository.calls.isEmpty())
    }

    @Test
    fun `a full game or a failed transfer is told and the hint is not sent`() = runTest {
        // Given
        hintRepository.failure = FunctionFailureException(reason = "TOO_MANY_HINTS")

        // When Then
        assertFailsWith<TooManyHintsException> { sendImageHintUseCase(gameId = "game", caption = "", jpeg = jpeg).toList() }
        hintRepository.failure = null
        hintRepository.calls.clear()
        hintRepository.uploadFailure = StorageFailureException()
        assertFailsWith<HintImageFailedException> { sendImageHintUseCase(gameId = "game", caption = "", jpeg = jpeg).toList() }
        assertTrue(hintRepository.calls.none { call -> call.startsWith("send:") })
    }
}
