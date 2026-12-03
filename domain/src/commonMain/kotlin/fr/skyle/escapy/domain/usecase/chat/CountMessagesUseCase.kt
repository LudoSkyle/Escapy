package fr.skyle.escapy.domain.usecase.chat

/**
 * The number of messages of the chat of a game, all of them, for its recap at the end. Null when they
 * could not be counted: a figure never stops the end from showing.
 */
interface CountMessagesUseCase {
    suspend operator fun invoke(gameId: String): Int?
}
