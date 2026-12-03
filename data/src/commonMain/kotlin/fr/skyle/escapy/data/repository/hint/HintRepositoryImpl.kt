package fr.skyle.escapy.data.repository.hint

import dev.gitlive.firebase.firestore.Direction
import dev.gitlive.firebase.firestore.toMilliseconds
import dev.gitlive.firebase.storage.Progress
import dev.gitlive.firebase.storage.StorageReference
import dev.gitlive.firebase.storage.storageMetadata
import dev.gitlive.firebase.storage.toByteArray
import dev.gitlive.firebase.storage.toData
import fr.skyle.escapy.data.document.HintDocument
import fr.skyle.escapy.data.document.PreparedHintDocument
import fr.skyle.escapy.data.document.toStoredHintTrigger
import fr.skyle.escapy.data.exception.FirebaseUnavailableException
import fr.skyle.escapy.data.exception.functionCall
import fr.skyle.escapy.data.exception.storageExceptionOf
import fr.skyle.escapy.data.exception.withFirestoreErrors
import fr.skyle.escapy.data.firebase.FirebaseProvider
import fr.skyle.escapy.data.firebase.FirebaseServices
import fr.skyle.escapy.data.function.BackendAction
import fr.skyle.escapy.data.function.GameRequest
import fr.skyle.escapy.data.function.HintRequest
import fr.skyle.escapy.data.function.SendDueHintsResponse
import fr.skyle.escapy.data.function.SendHintRequest
import fr.skyle.escapy.data.function.action
import fr.skyle.escapy.data.model.StoredHint
import fr.skyle.escapy.data.model.StoredPreparedHint
import fr.skyle.escapy.data.repository.hint.api.HintRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class HintRepositoryImpl(
    private val firebaseProvider: FirebaseProvider,
) : HintRepository {

    // The images read, by path, the latest last: a screen opened again shows them at once
    private val images = LinkedHashMap<String, ByteArray>()
    private val imagesLock = Mutex()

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
                        imagePath = hint.imagePath,
                        sentAtMs = hint.sentAt?.toMilliseconds()?.toLong(),
                    )
                }
            }
            .distinctUntilChanged()
            .withFirestoreErrors()

    override suspend fun sendHint(gameId: String, hintId: String, text: String, hasImage: Boolean) {
        val callable = services().functions.action(SEND_HINT)
        functionCall { callable.invoke(SendHintRequest(gameId = gameId, hintId = hintId, text = text, hasImage = hasImage)) }
    }

    override suspend fun reserveHintImage(gameId: String, hintId: String) {
        val callable = services().functions.action(RESERVE_HINT_IMAGE)
        functionCall { callable.invoke(HintRequest(gameId = gameId, hintId = hintId)) }
    }

    override fun uploadHintImage(gameId: String, hintId: String, jpeg: ByteArray): Flow<Float?> =
        services().storage.reference("$GAMES/$gameId/$HINTS/$hintId$JPEG_EXTENSION").uploadJpeg(jpeg = jpeg)

    override fun watchPreparedHints(gameId: String): Flow<List<StoredPreparedHint>> =
        services().firestore.collection(GAMES).document(gameId).collection(PREPARED_HINTS)
            .orderBy(CREATED_AT)
            .snapshots
            .map { snapshot ->
                snapshot.documents.map { document ->
                    val hint = document.data<PreparedHintDocument>()
                    StoredPreparedHint(
                        id = document.id,
                        text = hint.text,
                        imagePath = if (hint.hasImage) "$GAMES/$gameId/$HINTS/${document.id}$JPEG_EXTENSION" else null,
                        isSent = hint.sentAt != null,
                        missionId = hint.missionId,
                        trigger = hint.trigger?.toStoredHintTrigger(),
                        isTriggerCancelled = hint.triggerCancelled,
                    )
                }
            }
            .distinctUntilChanged()
            .withFirestoreErrors()

    override suspend fun sendPreparedHint(gameId: String, hintId: String) {
        val callable = services().functions.action(SEND_PREPARED_HINT)
        functionCall { callable.invoke(HintRequest(gameId = gameId, hintId = hintId)) }
    }

    override suspend fun sendDueHints(gameId: String): List<String> {
        val callable = services().functions.action(SEND_DUE_HINTS)
        return functionCall { callable.invoke(GameRequest(gameId = gameId)).data<SendDueHintsResponse>().sentHintIds }
    }

    override suspend fun cancelHintTrigger(gameId: String, hintId: String) {
        val callable = services().functions.action(CANCEL_HINT_TRIGGER)
        functionCall { callable.invoke(HintRequest(gameId = gameId, hintId = hintId)) }
    }

    override suspend fun readHintImage(imagePath: String): ByteArray {
        imagesLock.withLock { images[imagePath] }?.let { bytes -> return bytes }
        val bytes = try {
            services().storage.reference(imagePath).getData(IMAGE_MAX_BYTES).toByteArray()
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            throw storageExceptionOf(exception)
        }
        imagesLock.withLock {
            images.remove(imagePath)
            images[imagePath] = bytes
            while (images.size > IMAGES_KEPT) images.remove(images.keys.first())
        }
        return bytes
    }

    override suspend fun deleteHint(gameId: String, hintId: String) {
        val callable = services().functions.action(DELETE_HINT)
        functionCall { callable.invoke(HintRequest(gameId = gameId, hintId = hintId)) }
    }

    private companion object {
        const val GAMES = "games"
        const val HINTS = "hints"
        const val SENT_AT = "sentAt"
        val SEND_HINT = BackendAction(BackendAction.GAME, "sendHint")
        val RESERVE_HINT_IMAGE = BackendAction(BackendAction.GAME, "reserveHintImage")
        val DELETE_HINT = BackendAction(BackendAction.GAME, "deleteHint")
        val SEND_PREPARED_HINT = BackendAction(BackendAction.GAME, "sendPreparedHint")
        val SEND_DUE_HINTS = BackendAction(BackendAction.GAME, "sendDueHints")
        val CANCEL_HINT_TRIGGER = BackendAction(BackendAction.GAME, "cancelHintTrigger")
        const val PREPARED_HINTS = "preparedHints"
        const val CREATED_AT = "createdAt"
        const val JPEG_EXTENSION = ".jpg"
        // As the Storage rules allow
        const val IMAGE_MAX_BYTES = 3L * 1024 * 1024
        const val IMAGES_KEPT = 20
    }
}

/**
 * Sends a JPEG to this reference: the part sent, from 0 to 1, or null while the transfer does not
 * tell; completes once sent.
 */
internal fun StorageReference.uploadJpeg(jpeg: ByteArray): Flow<Float?> =
    flow {
        emit(null)
        putDataResumable(jpeg.toData(), storageMetadata { contentType = JPEG_TYPE }).collect { progress ->
            val total = progress.totalByteCount.toDouble()
            if (progress is Progress.Running && total > 0) {
                emit((progress.bytesTransferred.toDouble() / total).toFloat().coerceIn(0f, 1f))
            }
        }
        emit(1f)
    }.catch { exception -> throw storageExceptionOf(exception) }

private const val JPEG_TYPE = "image/jpeg"
