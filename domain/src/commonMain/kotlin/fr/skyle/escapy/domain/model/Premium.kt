package fr.skyle.escapy.domain.model

import kotlin.time.Instant

/**
 * How the premium is bought (ADR-0007), in the order the offers are shown: a pass of 7 days, paid
 * once, or a subscription renewed each month or each year. [offerId] is its package in the current
 * offering of RevenueCat.
 */
enum class PremiumPlan(val offerId: String) {
    EVENT_PASS(offerId = "event_pass"),
    MONTHLY(offerId = "\$rc_monthly"),
    YEARLY(offerId = "\$rc_annual"),
}

/** A plan of the premium and its price, as the store writes it for this user. */
data class PremiumOffer(
    val plan: PremiumPlan,
    val price: String,
)

/** What the store sells, and where the user manages what they bought (null where nothing is sold). */
data class PremiumOffers(
    val offers: List<PremiumOffer>,
    val manageSubscriptionsUrl: String?,
)

/** What the app knows of the premium once a purchase or a restoration is done. */
sealed interface PremiumRefresh {

    /** The server read the purchases: the premium lasts until [premiumUntil], null for none. */
    data class Refreshed(val premiumUntil: Instant?) : PremiumRefresh

    /**
     * The store took the payment, but the server could not read it yet: the notification of
     * RevenueCat brings the premium a little later, to the profile.
     */
    data object Delayed : PremiumRefresh
}
