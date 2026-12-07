package fr.skyle.escapy.ui.screen.premium.ui.model

/** What the premium screen tells in a message once a purchase or a restoration ends. */
enum class PremiumMessage {
    // The server read the purchase: the premium is there
    PURCHASED,
    // The store took the payment; the server reads it a little later
    PURCHASE_ARRIVING,
    RESTORED,
    NOTHING_TO_RESTORE,
    RESTORE_ARRIVING,
    PENDING,
    ALREADY_PURCHASED,
    UNAVAILABLE,
    NETWORK,
    FAILED,
}
