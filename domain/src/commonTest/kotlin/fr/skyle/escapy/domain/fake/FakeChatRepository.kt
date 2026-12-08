package fr.skyle.escapy.domain.fake

import fr.skyle.escapy.data.model.StoredMessage
import fr.skyle.escapy.data.repository.chat.api.ChatRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

class FakeChatRepository : ChatRepository {

    var messages: Flow<List<StoredMessage>> = emptyFlow()

    /** Thrown by the next sends and counts when set. */
    var failure: Exception? = null

    val sent = mutableListOf<String>()

    override fun watchMessages(gameId: String): Flow<List<StoredMessage>> = messages

    /** Counted by countMessages, which records each game counted and throws [failure] when set. */
    var messageCount = 0
    val counted = mutableListOf<String>()

    override suspend fun countMessages(gameId: String): Int {
        counted += gameId
        failure?.let { exception -> throw exception }
        return messageCount
    }

    override suspend fun sendMessage(gameId: String, authorId: String, username: String, avatarId: Int, text: String) {
        sent += "$gameId:$authorId:$username:$avatarId:$text"
        failure?.let { exception -> throw exception }
    }
}

fun storedMessage(id: String, authorId: String, sentAtMs: Long? = 1_000, isPending: Boolean = false): StoredMessage =
    StoredMessage(
        id = id,
        authorId = authorId,
        authorUsername = "Name of $authorId",
        authorAvatarId = 4,
        text = "Message $id",
        sentAtMs = sentAtMs,
        isPending = isPending,
    )
