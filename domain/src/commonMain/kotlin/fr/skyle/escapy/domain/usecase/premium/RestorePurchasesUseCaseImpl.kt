package fr.skyle.escapy.domain.usecase.premium

import fr.skyle.escapy.data.repository.account.api.AccountRepository
import fr.skyle.escapy.data.repository.purchase.api.PurchaseRepository
import fr.skyle.escapy.data.repository.session.api.SessionRepository
import fr.skyle.escapy.domain.mapper.withDomainExceptions
import fr.skyle.escapy.domain.model.PremiumRefresh

internal class RestorePurchasesUseCaseImpl(
    private val sessionRepository: SessionRepository,
    private val purchaseRepository: PurchaseRepository,
    private val accountRepository: AccountRepository,
) : RestorePurchasesUseCase {

    override suspend fun invoke(): PremiumRefresh {
        withDomainExceptions {
            val userId = sessionRepository.memberIdForPurchase()
            purchaseRepository.restore(userId = userId)
        }
        return accountRepository.refreshPremiumAfterPurchase()
    }
}
