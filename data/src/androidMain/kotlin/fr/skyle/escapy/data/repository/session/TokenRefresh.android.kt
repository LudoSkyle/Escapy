package fr.skyle.escapy.data.repository.session

import dev.gitlive.firebase.auth.FirebaseAuthException
import dev.gitlive.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException

// Android tells a reason it does not know in the message of an internal error
internal actual suspend fun refreshIdToken(user: FirebaseUser): TokenRefusal? =
    try {
        user.getIdToken(forceRefresh = true)
        null
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: FirebaseAuthException) {
        TokenRefusal(errorCode = exception.errorCode, message = exception.message)
    } catch (exception: Exception) {
        TokenRefusal(errorCode = null, message = exception.message)
    }
