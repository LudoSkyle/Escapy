package fr.skyle.escapy.data.repository.hint

import dev.gitlive.firebase.firestore.Direction
import dev.gitlive.firebase.firestore.toMilliseconds
import fr.skyle.escapy.data.document.HintDocument
import fr.skyle.escapy.data.exception.FirebaseUnavailableException
import fr.skyle.escapy.data.exception.functionCall
import fr.skyle.escapy.data.exception.withFirestoreErrors
import fr.skyle.escapy.data.firebase.FirebaseProvider
import fr.skyle.escapy.data.firebase.FirebaseServices
import fr.skyle.escapy.data.function.HintRequest
import fr.skyle.escapy.data.function.SendHintRequest
import fr.skyle.escapy.data.model.StoredHint
import fr.skyle.escapy.data.repository.hint.api.HintRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class HintRepositoryImpl(
    private val firebaseProvider: FirebaseProvider,
) : HintRepository {

    private fun services(): FirebaseServices =
        firebaseProvider.services() ?: throw FirebaseUnavailableException()

    override fun watchHints(gameId: String): Flow<List<StoredHint>> =
        services().firestore.collection(GAMES).document(gameId).collection(HINTS)
            .orderBy(SENT_AT, Direction.DESCENDING)
            .snapshots
            .map { snapshot ->
                snapshot.documents.map { document ->
                    val hint = document.data<HintDocument>()
                    StoredHint(
                        id = document.id,
                        type = hint.type,
                        text = hint.text,
                        sentAtMs = hint.sentAt?.toMilliseconds()?.toLong(),
                    )
                }
            }
            .distinctUntilChanged()
            .withFirestoreErrors()

    override suspend fun sendHint(gameId: String, hintId: String, text: String) {
        val callable = services().functions.httpsCallable(SEND_HINT)
        functionCall { callable.invoke(SendHintRequest(gameId = gameId, hintId = hintId, text = text)) }
    }

    override suspend fun deleteHint(gameId: String, hintId: String) {
        val callable = services().functions.httpsCallable(DELETE_HINT)
        functionCall { callable.invoke(HintRequest(gameId = gameId, hintId = hintId)) }
    }

    private companion object {
        const val GAMES = "games"
        const val HINTS = "hints"
        const val SENT_AT = "sentAt"
        const val SEND_HINT = "sendHint"
        const val DELETE_HINT = "deleteHint"
    }
}
