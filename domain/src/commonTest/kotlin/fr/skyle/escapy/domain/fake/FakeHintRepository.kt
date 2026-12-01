package fr.skyle.escapy.domain.fake

import fr.skyle.escapy.data.model.StoredHint
import fr.skyle.escapy.data.model.StoredPreparedHint
import fr.skyle.escapy.data.repository.hint.api.HintRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf

class FakeHintRepository : HintRepository {

    var hints: Flow<List<StoredHint>> = emptyFlow()
    var failure: Exception? = null
    val calls = mutableListOf<String>()

    override fun watchHints(gameId: String): Flow<List<StoredHint>> = hints

    /** What an upload emits, its failure thrown after. */
    var uploadProgress: List<Float?> = listOf(null, 0.5f, 1f)
    var uploadFailure: Exception? = null
    var image: ByteArray = byteArrayOf(1, 2, 3)

    override suspend fun sendHint(gameId: String, hintId: String, text: String, hasImage: Boolean) =
        record("send:$hintId:$text:$hasImage")

    override suspend fun reserveHintImage(gameId: String, hintId: String) = record("reserve:$hintId")

    override fun uploadHintImage(gameId: String, hintId: String, jpeg: ByteArray): Flow<Float?> {
        calls += "upload:$hintId:${jpeg.size}"
        val failure = uploadFailure
        return if (failure == null) flowOf(*uploadProgress.toTypedArray()) else kotlinx.coroutines.flow.flow { throw failure }
    }

    override suspend fun readHintImage(imagePath: String): ByteArray {
        record("read:$imagePath")
        return image
    }

    override suspend fun deleteHint(gameId: String, hintId: String) = record("delete:$hintId")

    var preparedHints: Flow<List<StoredPreparedHint>> = emptyFlow()

    override fun watchPreparedHints(gameId: String): Flow<List<StoredPreparedHint>> = preparedHints

    override suspend fun sendPreparedHint(gameId: String, hintId: String) = record("sendPrepared:$hintId")

    override suspend fun cancelHintTrigger(gameId: String, hintId: String) = record("cancelTrigger:$hintId")

    var dueHintIds: List<String> = emptyList()

    override suspend fun sendDueHints(gameId: String): List<String> {
        record("sendDue:$gameId")
        return dueHintIds
    }

    private fun record(call: String) {
        calls += call
        failure?.let { exception -> throw exception }
    }
}

fun storedHint(id: String, type: String = "TEXT", text: String = "Regardez sous le tapis", imagePath: String? = null): StoredHint =
    StoredHint(id = id, type = type, text = text, imagePath = imagePath, sentAtMs = 1_000L)
