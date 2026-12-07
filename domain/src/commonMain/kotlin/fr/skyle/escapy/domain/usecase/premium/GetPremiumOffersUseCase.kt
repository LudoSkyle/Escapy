package fr.skyle.escapy.domain.usecase.premium

import fr.skyle.escapy.domain.model.PremiumOffers

/**
 * The offers of the premium the store sells to the signed-in member. Throws GuestPurchaseException
 * for a guest, and PurchasesUnavailableException where nothing is sold.
 */
interface GetPremiumOffersUseCase {
    suspend operator fun invoke(): PremiumOffers
}
