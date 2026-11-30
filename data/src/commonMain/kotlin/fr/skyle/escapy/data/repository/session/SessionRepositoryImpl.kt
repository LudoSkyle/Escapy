package fr.skyle.escapy.data.repository.session

import dev.gitlive.firebase.auth.FirebaseAuthException
import fr.skyle.escapy.data.exception.isRevokedSession
import fr.skyle.escapy.data.firebase.FirebaseProvider
import fr.skyle.escapy.data.model.StoredSession
import fr.skyle.escapy.data.repository.session.api.SessionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal class SessionRepositoryImpl(
    private val firebaseProvider: FirebaseProvider,
) : SessionRepository {

    override fun watchSession(): Flow<StoredSession> {
        val auth = firebaseProvider.services()?.auth ?: return flowOf(StoredSession.SignedOut)
        // The token changes on a sign-in, a sign-out, and when a guest links an email: the same user,
        // which authStateChanged would not tell
        return auth.idTokenChanged
            .map { user ->
                if (user == null) {
                    StoredSession.SignedOut
                } else {
                    StoredSession.SignedIn(
                        userId = user.uid,
                        isAnonymous = user.isAnonymous,
                        email = user.email,
                        hasPassword = user.providerData.any { info -> info.providerId == PASSWORD_PROVIDER_ID },
                    )
                }
            }
            .distinctUntilChanged()
    }

    override suspend fun isSessionRevoked(): Boolean {
        val user = firebaseProvider.services()?.auth?.currentUser ?: return false
        return try {
            user.getIdToken(forceRefresh = true)
            false
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: FirebaseAuthException) {
            isRevokedSession(errorCode = exception.errorCode, message = exception.message)
        } catch (exception: Exception) {
            isRevokedSession(errorCode = null, message = exception.message)
        }
    }

    private companion object {
        // The id of the email and password sign-in in the providers of a user, on both platforms
        const val PASSWORD_PROVIDER_ID = "password"
    }
}
