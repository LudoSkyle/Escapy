package fr.skyle.escapy.domain.usecase.premium

import fr.skyle.escapy.domain.model.PremiumRefresh

/**
 * Gives the signed-in member the purchases the store of this phone knows, then asks the server to
 * read them: PremiumRefresh.Refreshed says until when the premium lasts, null when nothing was found.
 */
interface RestorePurchasesUseCase {
    suspend operator fun invoke(): PremiumRefresh
}
