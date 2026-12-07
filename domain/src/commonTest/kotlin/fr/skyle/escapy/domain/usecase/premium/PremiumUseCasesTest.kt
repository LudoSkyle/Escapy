package fr.skyle.escapy.domain.usecase.premium

import fr.skyle.escapy.data.exception.FunctionFailureException
import fr.skyle.escapy.data.exception.NetworkUnavailableException as DataNetworkUnavailableException
import fr.skyle.escapy.data.exception.PurchaseFailure
import fr.skyle.escapy.data.exception.PurchaseFailureException
import fr.skyle.escapy.data.model.StoredOffer
import fr.skyle.escapy.data.model.StoredSession
import fr.skyle.escapy.domain.exception.GuestPurchaseException
import fr.skyle.escapy.domain.exception.NetworkUnavailableException
import fr.skyle.escapy.domain.exception.PremiumRefreshFailedException
import fr.skyle.escapy.domain.exception.PurchaseCancelledException
import fr.skyle.escapy.domain.exception.PurchasePendingException
import fr.skyle.escapy.domain.exception.PurchasesUnavailableException
import fr.skyle.escapy.domain.fake.FakeAccountRepository
import fr.skyle.escapy.domain.fake.FakePurchaseRepository
import fr.skyle.escapy.domain.fake.FakeSessionRepository
import fr.skyle.escapy.domain.model.PremiumOffer
import fr.skyle.escapy.domain.model.PremiumOffers
import fr.skyle.escapy.domain.model.PremiumPlan
import fr.skyle.escapy.domain.model.PremiumRefresh
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant

class PremiumUseCasesTest {

    private val calls = mutableListOf<String>()
    private val sessionRepository = FakeSessionRepository()
    private val purchaseRepository = FakePurchaseRepository(calls = calls)
    private val accountRepository = FakeAccountRepository(calls = calls)

    private val getPremiumOffersUseCase = GetPremiumOffersUseCaseImpl(
        sessionRepository = sessionRepository,
        purchaseRepository = purchaseRepository,
    )
    private val buyPremiumUseCase = BuyPremiumUseCaseImpl(
        sessionRepository = sessionRepository,
        purchaseRepository = purchaseRepository,
        accountRepository = accountRepository,
    )
    private val restorePurchasesUseCase = RestorePurchasesUseCaseImpl(
        sessionRepository = sessionRepository,
        purchaseRepository = purchaseRepository,
        accountRepository = accountRepository,
    )
    private val refreshPremiumUseCase = RefreshPremiumUseCaseImpl(accountRepository = accountRepository)

    private val until = Instant.parse("2027-01-07T10:00:00Z")

    private fun signInMember() {
        sessionRepository.sessions = flowOf(
            StoredSession.SignedIn(userId = "member", isAnonymous = false, email = "member@escapy.app", hasPassword = true),
        )
    }

    private fun signInGuest() {
        sessionRepository.sessions = flowOf(
            StoredSession.SignedIn(userId = "guest", isAnonymous = true, email = null, hasPassword = false),
        )
    }

    @Test
    fun `the offers the app knows are shown in the order of their plans and an unknown one is left out`() = runTest {
        // Given
        signInMember()
        purchaseRepository.offers = listOf(
            StoredOffer(id = "\$rc_annual", price = "14,99 €"),
            StoredOffer(id = "lifetime", price = "99,99 €"),
            StoredOffer(id = "event_pass", price = "0,99 €"),
            StoredOffer(id = "\$rc_monthly", price = "1,99 €"),
        )

        // When
        val offers = getPremiumOffersUseCase()

        // Then
        assertEquals(
            expected = PremiumOffers(
                offers = listOf(
                    PremiumOffer(plan = PremiumPlan.EVENT_PASS, price = "0,99 €"),
                    PremiumOffer(plan = PremiumPlan.MONTHLY, price = "1,99 €"),
                    PremiumOffer(plan = PremiumPlan.YEARLY, price = "14,99 €"),
                ),
                manageSubscriptionsUrl = "https://store/subscriptions",
            ),
            actual = offers,
        )
        assertEquals(expected = listOf("offers:member"), actual = calls)
    }

    @Test
    fun `a guest is refused before the store is reached`() = runTest {
        // Given
        signInGuest()

        // When / Then
        assertFailsWith<GuestPurchaseException> { getPremiumOffersUseCase() }
        assertFailsWith<GuestPurchaseException> { buyPremiumUseCase(plan = PremiumPlan.MONTHLY) }
        assertFailsWith<GuestPurchaseException> { restorePurchasesUseCase() }
        assertEquals(expected = emptyList(), actual = calls)
    }

    @Test
    fun `a store that sells none of the plans of the app sells nothing`() = runTest {
        // Given
        signInMember()
        purchaseRepository.offers = listOf(StoredOffer(id = "lifetime", price = "99,99 €"))

        // When / Then
        assertFailsWith<PurchasesUnavailableException> { getPremiumOffersUseCase() }
    }

    @Test
    fun `a build that sells nothing says so`() = runTest {
        // Given
        signInMember()
        purchaseRepository.failure = PurchaseFailureException(failure = PurchaseFailure.UNAVAILABLE)

        // When / Then
        assertFailsWith<PurchasesUnavailableException> { getPremiumOffersUseCase() }
    }

    @Test
    fun `a member buys the offer of the plan for their uid then the server reads the purchase`() = runTest {
        // Given
        signInMember()
        accountRepository.premiumUntilMs = until.toEpochMilliseconds()

        // When
        val refresh = buyPremiumUseCase(plan = PremiumPlan.YEARLY)

        // Then
        assertEquals(expected = PremiumRefresh.Refreshed(premiumUntil = until), actual = refresh)
        assertEquals(expected = listOf("purchase:member:\$rc_annual", "refreshPremium"), actual = calls)
    }

    @Test
    fun `a purchase the server cannot read yet is not a failure`() = runTest {
        // Given
        signInMember()
        accountRepository.refreshFailure = FunctionFailureException(reason = "PURCHASES_UNAVAILABLE")

        // When
        val refresh = buyPremiumUseCase(plan = PremiumPlan.EVENT_PASS)

        // Then
        assertEquals(expected = PremiumRefresh.Delayed, actual = refresh)
    }

    @Test
    fun `a purchase closed by the user asks nothing of the server`() = runTest {
        // Given
        signInMember()
        purchaseRepository.failure = PurchaseFailureException(failure = PurchaseFailure.CANCELLED)

        // When / Then
        assertFailsWith<PurchaseCancelledException> { buyPremiumUseCase(plan = PremiumPlan.MONTHLY) }
        assertEquals(expected = listOf("purchase:member:\$rc_monthly"), actual = calls)
    }

    @Test
    fun `a payment the store waits for is told apart`() = runTest {
        // Given
        signInMember()
        purchaseRepository.failure = PurchaseFailureException(failure = PurchaseFailure.PENDING)

        // When / Then
        assertFailsWith<PurchasePendingException> { buyPremiumUseCase(plan = PremiumPlan.MONTHLY) }
    }

    @Test
    fun `a restoration with nothing to restore gives no premium`() = runTest {
        // Given
        signInMember()

        // When
        val refresh = restorePurchasesUseCase()

        // Then
        assertEquals(expected = PremiumRefresh.Refreshed(premiumUntil = null), actual = refresh)
        assertEquals(expected = listOf("restore:member", "refreshPremium"), actual = calls)
    }

    @Test
    fun `the premium read again gives until when it lasts`() = runTest {
        // Given
        accountRepository.premiumUntilMs = until.toEpochMilliseconds()

        // When / Then
        assertEquals(expected = until, actual = refreshPremiumUseCase())
    }

    @Test
    fun `RevenueCat out of reach of the server is told apart from the network`() = runTest {
        // Given
        accountRepository.refreshFailure = FunctionFailureException(reason = "PURCHASES_UNAVAILABLE")

        // When / Then
        assertFailsWith<PremiumRefreshFailedException> { refreshPremiumUseCase() }

        // Given
        accountRepository.refreshFailure = DataNetworkUnavailableException()

        // When / Then
        assertFailsWith<NetworkUnavailableException> { refreshPremiumUseCase() }
    }
}
