package fr.skyle.escapy.data.repository.session.api

import fr.skyle.escapy.data.model.StoredSession
import kotlinx.coroutines.flow.Flow

interface SessionRepository {

    /** The current session, then each change: sign-in, sign-out, account deleted elsewhere. */
    fun watchSession(): Flow<StoredSession>

    /**
     * Whether the session kept on the device is over for the server: the token of the user refreshed
     * now, and refused. False when it is valid, without a session, or when it cannot tell (offline).
     */
    suspend fun isSessionRevoked(): Boolean
}
