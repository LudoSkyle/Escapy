package fr.skyle.escapy.domain.usecase.chat

import fr.skyle.escapy.data.repository.chat.api.ChatRepository
import kotlinx.coroutines.CancellationException

internal class CountMessagesUseCaseImpl(
    private val chatRepository: ChatRepository,
) : CountMessagesUseCase {

    override suspend fun invoke(gameId: String): Int? =
        try {
            chatRepository.countMessages(gameId = gameId)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            // Refused or unreachable: the recap shows without it
            null
        }
}
