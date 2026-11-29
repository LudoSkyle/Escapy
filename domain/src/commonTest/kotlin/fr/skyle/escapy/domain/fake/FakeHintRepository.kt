package fr.skyle.escapy.domain.fake

import fr.skyle.escapy.data.model.StoredHint
import fr.skyle.escapy.data.repository.hint.api.HintRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

class FakeHintRepository : HintRepository {

    var hints: Flow<List<StoredHint>> = emptyFlow()
    var failure: Exception? = null
    val calls = mutableListOf<String>()

    override fun watchHints(gameId: String): Flow<List<StoredHint>> = hints

    override suspend fun sendHint(gameId: String, hintId: String, text: String) = record("send:$hintId:$text")

    override suspend fun deleteHint(gameId: String, hintId: String) = record("delete:$hintId")

    private fun record(call: String) {
        calls += call
        failure?.let { exception -> throw exception }
    }
}

fun storedHint(id: String, type: String = "TEXT", text: String = "Regardez sous le tapis"): StoredHint =
    StoredHint(id = id, type = type, text = text, sentAtMs = 1_000L)
