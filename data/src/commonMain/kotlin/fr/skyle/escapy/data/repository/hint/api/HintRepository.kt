package fr.skyle.escapy.data.repository.hint.api

import fr.skyle.escapy.data.model.StoredHint
import fr.skyle.escapy.data.model.StoredPreparedHint
import kotlinx.coroutines.flow.Flow

interface HintRepository {

    /**
     * The hints of a game, the newest first, then each change. Throws AccessDeniedException once the
     * user is no longer a member.
     */
    fun watchHints(gameId: String): Flow<List<StoredHint>>

    /**
     * Sends a hint to the players of a game the signed-in user runs; [hintId] is new. An image hint
     * ([hasImage]) has its image sent first, under its reserved id.
     */
    suspend fun sendHint(gameId: String, hintId: String, text: String, hasImage: Boolean)

    /** Reserves the id of an image hint, before its image is sent: the server counts it. */
    suspend fun reserveHintImage(gameId: String, hintId: String)

    /**
     * Sends the image of a reserved hint, a JPEG, to Storage: the part sent, from 0 to 1, or null
     * while the transfer does not tell; completes once sent.
     */
    fun uploadHintImage(gameId: String, hintId: String, jpeg: ByteArray): Flow<Float?>

    /**
     * The bytes of the image of a hint, read once and kept in memory. Throws AccessDeniedException
     * once the user is no longer a member.
     */
    suspend fun readHintImage(imagePath: String): ByteArray

    /** The hints prepared in the scenario of a game, in their order, for its game master only. */
    fun watchPreparedHints(gameId: String): Flow<List<StoredPreparedHint>>

    /** Sends a prepared hint to the players of a started game; sent again, it is sent once. */
    suspend fun sendPreparedHint(gameId: String, hintId: String)

    /**
     * Asks the server to send the prepared hints of a game whose trigger happened, for its game
     * master: the server decides by its own clock. Returns the hints sent.
     */
    suspend fun sendDueHints(gameId: String): List<String>

    /**
     * Cancels for good the sending on its own of a prepared hint of a game, for its game master: it
     * goes by hand only. Cancelled again, or already sent, it is left as it is.
     */
    suspend fun cancelHintTrigger(gameId: String, hintId: String)

    /** Removes a hint; a hint already removed is no error. */
    suspend fun deleteHint(gameId: String, hintId: String)
}
