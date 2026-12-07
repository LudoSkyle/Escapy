package fr.skyle.escapy.domain.fake

import fr.skyle.escapy.data.model.StoredOffer
import fr.skyle.escapy.data.repository.purchase.api.PurchaseRepository

class FakePurchaseRepository(
    // Shares the calls of another fake, to check their order
    private val calls: MutableList<String> = mutableListOf(),
) : PurchaseRepository {

    override var manageSubscriptionsUrl: String? = "https://store/subscriptions"

    var offers: List<StoredOffer> = emptyList()
    var failure: Exception? = null

    override suspend fun offers(userId: String): List<StoredOffer> {
        calls += "offers:$userId"
        failure?.let { exception -> throw exception }
        return offers
    }

    override suspend fun purchase(userId: String, offerId: String) {
        calls += "purchase:$userId:$offerId"
        failure?.let { exception -> throw exception }
    }

    override suspend fun restore(userId: String) {
        calls += "restore:$userId"
        failure?.let { exception -> throw exception }
    }
}
