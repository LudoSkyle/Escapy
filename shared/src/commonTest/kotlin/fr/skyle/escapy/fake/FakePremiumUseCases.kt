package fr.skyle.escapy.fake

import fr.skyle.escapy.domain.model.PremiumOffer
import fr.skyle.escapy.domain.model.PremiumOffers
import fr.skyle.escapy.domain.model.PremiumPlan
import fr.skyle.escapy.domain.model.PremiumRefresh
import fr.skyle.escapy.domain.usecase.premium.BuyPremiumUseCase
import fr.skyle.escapy.domain.usecase.premium.GetPremiumOffersUseCase
import fr.skyle.escapy.domain.usecase.premium.RefreshPremiumUseCase
import fr.skyle.escapy.domain.usecase.premium.RestorePurchasesUseCase
import fr.skyle.escapy.domain.usecase.premium.WatchPremiumUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.time.Instant

class FakeGetPremiumOffersUseCase : FakeAction(), GetPremiumOffersUseCase {

    var offers = PremiumOffers(
        offers = listOf(
            PremiumOffer(plan = PremiumPlan.EVENT_PASS, price = "0,99 €"),
            PremiumOffer(plan = PremiumPlan.MONTHLY, price = "1,99 €"),
            PremiumOffer(plan = PremiumPlan.YEARLY, price = "14,99 €"),
        ),
        manageSubscriptionsUrl = "https://store/subscriptions",
    )

    override suspend fun invoke(): PremiumOffers {
        record("offers")
        return offers
    }
}

class FakeBuyPremiumUseCase : FakeAction(), BuyPremiumUseCase {

    var refresh: PremiumRefresh = PremiumRefresh.Refreshed(premiumUntil = Instant.parse("2027-01-07T10:00:00Z"))

    override suspend fun invoke(plan: PremiumPlan): PremiumRefresh {
        record(plan.name)
        return refresh
    }
}

class FakeRestorePurchasesUseCase : FakeAction(), RestorePurchasesUseCase {

    var refresh: PremiumRefresh = PremiumRefresh.Refreshed(premiumUntil = null)

    override suspend fun invoke(): PremiumRefresh {
        record("restore")
        return refresh
    }
}

class FakeRefreshPremiumUseCase : FakeAction(), RefreshPremiumUseCase {
    override suspend fun invoke(): Instant? {
        record("refresh")
        return null
    }
}

class FakeWatchPremiumUseCase : WatchPremiumUseCase {

    // No premium until a test gives one: the profile shows without waiting for it
    val premiumUntil = MutableStateFlow<Instant?>(null)

    override fun invoke(userId: String): Flow<Instant?> = premiumUntil
}
