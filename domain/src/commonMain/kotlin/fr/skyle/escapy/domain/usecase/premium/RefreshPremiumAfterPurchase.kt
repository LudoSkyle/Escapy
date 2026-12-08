package fr.skyle.escapy.domain.usecase.premium

import fr.skyle.escapy.data.repository.account.api.AccountRepository
import fr.skyle.escapy.domain.model.PremiumRefresh
import kotlinx.coroutines.CancellationException
import kotlin.time.Instant

/**
 * The premium the server reads once the store took a purchase or a restoration. Whatever stops it
 * (no network, RevenueCat out of reach) delays the premium without undoing the purchase: the
 * notification of RevenueCat brings it to the profile.
 */
internal suspend fun AccountRepository.refreshPremiumAfterPurchase(): PremiumRefresh =
    try {
        PremiumRefresh.Refreshed(premiumUntil = refreshPremium()?.let(Instant::fromEpochMilliseconds))
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: Exception) {
        PremiumRefresh.Delayed
    }
