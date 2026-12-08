package fr.skyle.escapy.data.repository.purchase

import fr.skyle.escapy.data.exception.PurchaseFailure
import fr.skyle.escapy.data.exception.PurchaseFailureException
import fr.skyle.escapy.data.model.StoredOffer
import fr.skyle.escapy.data.repository.purchase.api.PurchaseRepository

/**
 * The purchases of a build that sells nothing: iOS, until the products of the App Store exist, and an
 * Android build without the key of RevenueCat (debug, emulators), which never reaches it.
 */
internal class UnavailablePurchaseRepository : PurchaseRepository {

    override val manageSubscriptionsUrl: String? = null

    override suspend fun offers(userId: String): List<StoredOffer> = unavailable()

    override suspend fun purchase(userId: String, offerId: String) = unavailable()

    override suspend fun restore(userId: String) = unavailable()

    private fun unavailable(): Nothing = throw PurchaseFailureException(failure = PurchaseFailure.UNAVAILABLE)
}
