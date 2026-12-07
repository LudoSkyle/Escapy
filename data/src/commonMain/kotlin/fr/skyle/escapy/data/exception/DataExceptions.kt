package fr.skyle.escapy.data.exception

/** Why Firebase Auth refused, whatever the platform: both throw the same codes. */
enum class AuthFailure {
    // Wrong password, unknown email, or both, which the server may not tell apart on purpose
    INVALID_CREDENTIALS,
    EMAIL_ALREADY_IN_USE,
    WEAK_PASSWORD,
    INVALID_EMAIL,
    TOO_MANY_REQUESTS,
    RECENT_SIGN_IN_REQUIRED,
    // The Google account already belongs to another account of Escapy: a guest cannot be linked to it
    CREDENTIAL_ALREADY_IN_USE,
    // An account already has this email, with another way to sign in (a password)
    ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL,
    // Signed in again with another account than the one of the session
    USER_MISMATCH,
    UNKNOWN,
}

/** Firebase Auth refused a call. */
class AuthFailureException(
    val failure: AuthFailure,
    cause: Throwable? = null,
) : Exception("Firebase Auth refused: $failure", cause)

/** A Cloud Function refused a call, for the [reason] it sent (see docs/Backend/README.md). */
class FunctionFailureException(
    val reason: String?,
    cause: Throwable? = null,
) : Exception("A Cloud Function refused: ${reason ?: "no reason"}", cause)

/** Firestore refused to read: the user is no longer allowed to, such as a player excluded from a game. */
class AccessDeniedException(
    cause: Throwable? = null,
) : Exception("Firestore refused to read", cause)

/** Storage refused or failed a transfer, for a reason other than the network or the rules. */
class StorageFailureException(
    cause: Throwable? = null,
) : Exception("Storage failed", cause)

/** The server could not be reached. */
class NetworkUnavailableException(
    cause: Throwable? = null,
) : Exception("The server could not be reached", cause)

/** Firebase did not start: a build without the private Firebase files. */
class FirebaseUnavailableException : Exception("Firebase did not start")

/** A zip archive that cannot be read: damaged, too large, ciphered, or of a kind the app does not read. */
class InvalidArchiveException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/** An archive of a scenario made by a newer version of the app, in a form this one does not know. */
class ArchiveTooNewException(
    val version: Int,
) : Exception("The archive is of version $version")

/** Why a purchase did not happen, whatever the store. */
enum class PurchaseFailure {
    // The user closed the sheet of the store: nothing to say
    CANCELLED,
    // This build or this phone cannot buy: no store, no key, the store refusing this account
    UNAVAILABLE,
    // The store waits for the payment (a bank to confirm, cash to pay): the premium comes once paid
    PENDING,
    // The store says this account of the store already has it
    ALREADY_OWNED,
    NETWORK,
    UNKNOWN,
}

/** A purchase, an offer or a restoration failed, for [failure]. */
class PurchaseFailureException(
    val failure: PurchaseFailure,
    cause: Throwable? = null,
) : Exception("The purchase failed: $failure", cause)
