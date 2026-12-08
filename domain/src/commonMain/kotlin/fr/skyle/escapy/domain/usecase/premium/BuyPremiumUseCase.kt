package fr.skyle.escapy.domain.usecase.premium

import fr.skyle.escapy.domain.model.PremiumPlan
import fr.skyle.escapy.domain.model.PremiumRefresh

/**
 * Buys the premium as [plan], then asks the server to read the purchase. A purchase the store
 * confirmed is never a failure: if the server cannot read it yet, the premium comes later
 * (PremiumRefresh.Delayed). Throws PurchaseCancelledException when the user closes the store.
 */
interface BuyPremiumUseCase {
    suspend operator fun invoke(plan: PremiumPlan): PremiumRefresh
}
