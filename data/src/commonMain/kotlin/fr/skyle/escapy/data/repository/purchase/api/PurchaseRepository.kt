package fr.skyle.escapy.data.repository.purchase.api

import fr.skyle.escapy.data.model.StoredOffer

/**
 * The purchases of the premium, through the store of the phone and RevenueCat (ADR-0007). Each call
 * names the user it buys for, their Firebase uid, the id RevenueCat knows them by: the server reads
 * the purchases of that id only. A call that fails throws a PurchaseFailureException.
 */
interface PurchaseRepository {

    /** The page of the store where the user manages their subscriptions; null where nothing is sold. */
    val manageSubscriptionsUrl: String?

    /** The offers of the current offering, as the store prices them for this user. */
    suspend fun offers(userId: String): List<StoredOffer>

    /** Buys the offer [offerId] (StoredOffer.id), once the store confirms it. */
    suspend fun purchase(userId: String, offerId: String)

    /** Gives the user the purchases the store of this phone knows, made on another device or account. */
    suspend fun restore(userId: String)
}
