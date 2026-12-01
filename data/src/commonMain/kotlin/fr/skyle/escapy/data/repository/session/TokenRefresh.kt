package fr.skyle.escapy.data.repository.session

import dev.gitlive.firebase.auth.FirebaseUser

/**
 * Why the refresh of a token failed: the error code of Firebase Auth, and a message that carries
 * the reason the server gave, when the platform keeps it.
 */
internal data class TokenRefusal(
    val errorCode: String?,
    val message: String?,
)

/**
 * Forces a refresh of the token of [user], null once it is done. Each platform reads the reason of
 * a refusal where its SDK keeps it: iOS puts a reason it does not know in the underlying errors of an
 * internal error, which the exception of GitLive does not carry.
 */
internal expect suspend fun refreshIdToken(user: FirebaseUser): TokenRefusal?
