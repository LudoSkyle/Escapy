package fr.skyle.escapy.data.repository.session

import dev.gitlive.firebase.auth.FirebaseUser
import dev.gitlive.firebase.auth.ios
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSError
import platform.Foundation.NSUnderlyingErrorKey
import kotlin.coroutines.resume

internal actual suspend fun refreshIdToken(user: FirebaseUser): TokenRefusal? {
    val error = suspendCancellableCoroutine<NSError?> { continuation ->
        @OptIn(ExperimentalForeignApi::class)
        user.ios.getIDTokenResultForcingRefresh(true) { _, error -> continuation.resume(error) }
    }
    return error?.let(::tokenRefusalOf)
}

/**
 * The refusal an error of the iOS SDK tells: its code is named in its user info, and a reason the SDK
 * does not know (INVALID_REFRESH_TOKEN) is an internal error, the answer of the server in its
 * underlying errors.
 */
internal fun tokenRefusalOf(error: NSError): TokenRefusal {
    val reasons = generateSequence(error) { cause -> cause.userInfo[NSUnderlyingErrorKey] as? NSError }
        .mapNotNull { cause -> (cause.userInfo[DESERIALIZED_RESPONSE_KEY] as? Map<*, *>)?.get("message") as? String }
        .toList()
    return TokenRefusal(
        errorCode = error.userInfo[ERROR_NAME_KEY] as? String,
        message = (listOf(error.localizedDescription) + reasons).joinToString(separator = " "),
    )
}

// The keys of the user info of an error of Firebase Auth on iOS
private const val ERROR_NAME_KEY = "FIRAuthErrorUserInfoNameKey"
private const val DESERIALIZED_RESPONSE_KEY = "FIRAuthErrorUserInfoDeserializedResponseKey"
