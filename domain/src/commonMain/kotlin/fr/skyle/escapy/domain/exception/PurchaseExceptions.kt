package fr.skyle.escapy.domain.exception

/** The user closed the sheet of the store: nothing was bought, and nothing is to be said. */
class PurchaseCancelledException(cause: Throwable? = null) : Exception("Purchase cancelled", cause)

/** This version of the app or this phone cannot buy the premium (no store, no offer, iOS for now). */
class PurchasesUnavailableException(cause: Throwable? = null) : Exception("Purchases unavailable", cause)

/** The store waits for the payment: the premium comes once the payment is confirmed. */
class PurchasePendingException(cause: Throwable? = null) : Exception("Purchase pending", cause)

/** The account of the store already has this offer: restoring the purchases gives it. */
class AlreadyPurchasedException(cause: Throwable? = null) : Exception("Already purchased", cause)

/** The store refused the purchase, for a reason it does not tell. */
class PurchaseFailedException(cause: Throwable? = null) : Exception("Purchase failed", cause)

/** A guest buys nothing: a purchase tied to an account nobody can sign in to again would be lost. */
class GuestPurchaseException : Exception("A guest cannot buy")

/** The server could not read the purchases of the user: the premium stays as it was. */
class PremiumRefreshFailedException(cause: Throwable? = null) : Exception("Premium not refreshed", cause)
