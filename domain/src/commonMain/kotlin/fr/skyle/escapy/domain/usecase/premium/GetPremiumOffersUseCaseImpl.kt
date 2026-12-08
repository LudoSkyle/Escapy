package fr.skyle.escapy.domain.usecase.premium

import fr.skyle.escapy.data.repository.purchase.api.PurchaseRepository
import fr.skyle.escapy.data.repository.session.api.SessionRepository
import fr.skyle.escapy.domain.exception.PurchasesUnavailableException
import fr.skyle.escapy.domain.mapper.toPremiumOffers
import fr.skyle.escapy.domain.mapper.withDomainExceptions
import fr.skyle.escapy.domain.model.PremiumOffers

internal class GetPremiumOffersUseCaseImpl(
    private val sessionRepository: SessionRepository,
    private val purchaseRepository: PurchaseRepository,
) : GetPremiumOffersUseCase {

    override suspend fun invoke(): PremiumOffers =
        withDomainExceptions {
            val userId = sessionRepository.memberIdForPurchase()
            val offers = purchaseRepository.offers(userId = userId).toPremiumOffers()
            // A store that sells none of the plans of the app sells nothing here
            if (offers.isEmpty()) throw PurchasesUnavailableException()
            PremiumOffers(offers = offers, manageSubscriptionsUrl = purchaseRepository.manageSubscriptionsUrl)
        }
}
