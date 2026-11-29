package fr.skyle.escapy.data.repository.hint.api

import fr.skyle.escapy.data.model.StoredHint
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

    /** Removes a hint; a hint already removed is no error. */
    suspend fun deleteHint(gameId: String, hintId: String)
}
