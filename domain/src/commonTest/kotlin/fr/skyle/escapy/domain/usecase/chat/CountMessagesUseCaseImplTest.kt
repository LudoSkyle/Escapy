package fr.skyle.escapy.domain.usecase.chat

import fr.skyle.escapy.data.exception.NetworkUnavailableException
import fr.skyle.escapy.domain.fake.FakeChatRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CountMessagesUseCaseImplTest {

    private val chatRepository = FakeChatRepository()

    private val useCase = CountMessagesUseCaseImpl(chatRepository = chatRepository)

    @Test
    fun `the messages of the game are counted and a failure counts none`() = runTest {
        // Given
        chatRepository.messageCount = 248
        val counted = useCase(gameId = "game")
        chatRepository.failure = NetworkUnavailableException()

        // When
        val failed = useCase(gameId = "game")

        // Then
        assertEquals(expected = 248, actual = counted)
        assertNull(failed)
        assertEquals(expected = listOf("game", "game"), actual = chatRepository.counted)
    }
}
