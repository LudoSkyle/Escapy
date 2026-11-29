package fr.skyle.escapy.data.repository.hint.api

import fr.skyle.escapy.data.model.StoredHint
import kotlinx.coroutines.flow.Flow

interface HintRepository {

    /**
     * The hints of a game, the newest first, then each change. Throws AccessDeniedException once the
     * user is no longer a member.
     */
    fun watchHints(gameId: String): Flow<List<StoredHint>>

    /** Sends a hint to the players of a game the signed-in user runs; [hintId] is new. */
    suspend fun sendHint(gameId: String, hintId: String, text: String)

    /** Removes a hint; a hint already removed is no error. */
    suspend fun deleteHint(gameId: String, hintId: String)
}
