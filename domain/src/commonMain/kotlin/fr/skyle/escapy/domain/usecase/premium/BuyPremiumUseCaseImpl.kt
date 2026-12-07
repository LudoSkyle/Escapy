package fr.skyle.escapy.domain.usecase.premium

import fr.skyle.escapy.data.repository.account.api.AccountRepository
import fr.skyle.escapy.data.repository.purchase.api.PurchaseRepository
import fr.skyle.escapy.data.repository.session.api.SessionRepository
import fr.skyle.escapy.domain.mapper.withDomainExceptions
import fr.skyle.escapy.domain.model.PremiumPlan
import fr.skyle.escapy.domain.model.PremiumRefresh

internal class BuyPremiumUseCaseImpl(
    private val sessionRepository: SessionRepository,
    private val purchaseRepository: PurchaseRepository,
    private val accountRepository: AccountRepository,
) : BuyPremiumUseCase {

    override suspend fun invoke(plan: PremiumPlan): PremiumRefresh {
        withDomainExceptions {
            val userId = sessionRepository.memberIdForPurchase()
            purchaseRepository.purchase(userId = userId, offerId = plan.offerId)
        }
        return accountRepository.refreshPremiumAfterPurchase()
    }
}
