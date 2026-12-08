package fr.skyle.escapy.data.exception

import dev.gitlive.firebase.FirebaseNetworkException
import dev.gitlive.firebase.FirebaseTooManyRequestsException
import dev.gitlive.firebase.auth.FirebaseAuthException
import dev.gitlive.firebase.firestore.FirebaseFirestoreException
import dev.gitlive.firebase.firestore.FirestoreExceptionCode
import dev.gitlive.firebase.functions.FirebaseFunctionsException
import dev.gitlive.firebase.functions.FunctionsExceptionCode
import dev.gitlive.firebase.storage.FirebaseStorageException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

/** The failure of an error code of Firebase Auth, the same on Android and iOS. */
internal fun authFailureOf(errorCode: String?): AuthFailure =
    when (errorCode) {
        "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND", "ERROR_INVALID_CREDENTIAL", "ERROR_USER_DISABLED",
        -> AuthFailure.INVALID_CREDENTIALS
        "ERROR_EMAIL_ALREADY_IN_USE" -> AuthFailure.EMAIL_ALREADY_IN_USE
        "ERROR_CREDENTIAL_ALREADY_IN_USE" -> AuthFailure.CREDENTIAL_ALREADY_IN_USE
        "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" -> AuthFailure.ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL
        "ERROR_USER_MISMATCH" -> AuthFailure.USER_MISMATCH
        "ERROR_WEAK_PASSWORD" -> AuthFailure.WEAK_PASSWORD
        "ERROR_INVALID_EMAIL" -> AuthFailure.INVALID_EMAIL
        "ERROR_TOO_MANY_REQUESTS" -> AuthFailure.TOO_MANY_REQUESTS
        "ERROR_REQUIRES_RECENT_LOGIN" -> AuthFailure.RECENT_SIGN_IN_REQUIRED
        else -> AuthFailure.UNKNOWN
    }

/**
 * Whether a failure to refresh the token of the user means their session is over: the account was
 * deleted or disabled, or the server refuses the token. Neither SDK knows a refused refresh token
 * (INVALID_REFRESH_TOKEN): both tell an internal error, its reason in the message (see
 * refreshIdToken). A lost network, or an internal error for another reason, is no end of the session.
 */
internal fun isRevokedSession(errorCode: String?, message: String?): Boolean =
    errorCode in REVOKED_SESSION_CODES || REVOKED_SESSION_MESSAGES.any { reason -> message?.contains(reason) == true }

private val REVOKED_SESSION_CODES = setOf(
    "ERROR_USER_NOT_FOUND",
    "ERROR_USER_DISABLED",
    "ERROR_USER_TOKEN_EXPIRED",
    "ERROR_INVALID_USER_TOKEN",
)

private val REVOKED_SESSION_MESSAGES = listOf("INVALID_REFRESH_TOKEN", "USER_NOT_FOUND", "USER_DISABLED", "TOKEN_EXPIRED")

/** The reason a Cloud Function sent in the details of its refusal. */
internal fun functionReasonOf(details: Any?): String? =
    (details as? Map<*, *>)?.get("reason") as? String

/** Runs a call to Firebase Auth, its errors turned into the exceptions of this module. */
internal suspend fun <T> authCall(block: suspend () -> T): T =
    try {
        block()
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: FirebaseAuthException) {
        if (exception.errorCode == "ERROR_NETWORK_REQUEST_FAILED") {
            throw NetworkUnavailableException(cause = exception)
        }
        throw AuthFailureException(failure = authFailureOf(exception.errorCode), cause = exception)
    } catch (exception: FirebaseNetworkException) {
        throw NetworkUnavailableException(cause = exception)
    } catch (exception: FirebaseTooManyRequestsException) {
        throw AuthFailureException(failure = AuthFailure.TOO_MANY_REQUESTS, cause = exception)
    }

/** Runs a call to a Cloud Function, its errors turned into the exceptions of this module. */
internal suspend fun <T> functionCall(block: suspend () -> T): T =
    try {
        block()
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: FirebaseFunctionsException) {
        when (exception.code) {
            FunctionsExceptionCode.UNAVAILABLE, FunctionsExceptionCode.DEADLINE_EXCEEDED ->
                throw NetworkUnavailableException(cause = exception)
            else -> throw FunctionFailureException(reason = functionReasonOf(exception.details), cause = exception)
        }
    } catch (exception: FirebaseNetworkException) {
        throw NetworkUnavailableException(cause = exception)
    }

/**
 * An observation of Firestore, a refusal turned into AccessDeniedException: Firestore stops an
 * observation once its rules no longer let the user read, such as a player excluded from a game.
 */
internal fun <T> Flow<T>.withFirestoreErrors(): Flow<T> =
    catch { exception ->
        if (exception is FirebaseFirestoreException && exception.code == FirestoreExceptionCode.PERMISSION_DENIED) {
            throw AccessDeniedException(cause = exception)
        }
        throw exception
    }

/**
 * Runs a write to Firestore, a refusal of its rules turned into AccessDeniedException and a lost
 * network into NetworkUnavailableException.
 */
internal suspend fun <T> firestoreWrite(block: suspend () -> T): T =
    try {
        block()
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: FirebaseFirestoreException) {
        when (exception.code) {
            FirestoreExceptionCode.PERMISSION_DENIED -> throw AccessDeniedException(cause = exception)
            FirestoreExceptionCode.UNAVAILABLE -> throw NetworkUnavailableException(cause = exception)
            else -> throw exception
        }
    } catch (exception: FirebaseNetworkException) {
        throw NetworkUnavailableException(cause = exception)
    }

/**
 * A Storage error as an exception of this module: a refusal of its rules is AccessDeniedException, a
 * transfer that gave up retrying is NetworkUnavailableException.
 */
internal fun storageExceptionOf(exception: Throwable): Throwable =
    when {
        exception is CancellationException -> exception
        exception is FirebaseNetworkException -> NetworkUnavailableException(cause = exception)
        exception !is FirebaseStorageException -> exception
        exception.errorCode == FirebaseStorageException.ERROR_NOT_AUTHORIZED ||
            exception.errorCode == FirebaseStorageException.ERROR_NOT_AUTHENTICATED -> AccessDeniedException(cause = exception)
        exception.errorCode == FirebaseStorageException.ERROR_RETRY_LIMIT_EXCEEDED -> NetworkUnavailableException(cause = exception)
        else -> StorageFailureException(cause = exception)
    }
