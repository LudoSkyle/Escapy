package fr.skyle.escapy.ui.screen.premium

import fr.skyle.escapy.domain.exception.NetworkUnavailableException
import fr.skyle.escapy.domain.exception.PurchaseCancelledException
import fr.skyle.escapy.domain.exception.PurchasePendingException
import fr.skyle.escapy.domain.exception.PurchasesUnavailableException
import fr.skyle.escapy.domain.model.PremiumPlan
import fr.skyle.escapy.domain.model.PremiumRefresh
import fr.skyle.escapy.domain.model.Profile
import fr.skyle.escapy.domain.model.Session
import fr.skyle.escapy.fake.FakeBuyPremiumUseCase
import fr.skyle.escapy.fake.FakeGetPremiumOffersUseCase
import fr.skyle.escapy.fake.FakeRefreshPremiumUseCase
import fr.skyle.escapy.fake.FakeRestorePurchasesUseCase
import fr.skyle.escapy.fake.FakeWatchProfileUseCase
import fr.skyle.escapy.fake.FakeWatchSessionUseCase
import fr.skyle.escapy.test.MainDispatcherTest
import fr.skyle.escapy.ui.screen.premium.ui.PremiumViewModel
import fr.skyle.escapy.ui.screen.premium.ui.PremiumViewModel.OffersState
import fr.skyle.escapy.ui.screen.premium.ui.PremiumViewModel.PremiumEvent
import fr.skyle.escapy.ui.screen.premium.ui.model.PremiumMessage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class PremiumViewModelTest : MainDispatcherTest() {

    private val watchSessionUseCase = FakeWatchSessionUseCase()
    private val watchProfileUseCase = FakeWatchProfileUseCase()
    private val getPremiumOffersUseCase = FakeGetPremiumOffersUseCase()
    private val buyPremiumUseCase = FakeBuyPremiumUseCase()
    private val restorePurchasesUseCase = FakeRestorePurchasesUseCase()
    private val refreshPremiumUseCase = FakeRefreshPremiumUseCase()

    private val now = Instant.parse("2026-12-07T10:00:00Z")

    private val viewModel = PremiumViewModel(
        watchSessionUseCase = watchSessionUseCase,
        watchProfileUseCase = watchProfileUseCase,
        getPremiumOffersUseCase = getPremiumOffersUseCase,
        buyPremiumUseCase = buyPremiumUseCase,
        restorePurchasesUseCase = restorePurchasesUseCase,
        refreshPremiumUseCase = refreshPremiumUseCase,
        clock = object : Clock {
            override fun now(): Instant = now
        },
    )

    private val member = Session.SignedIn(userId = "member", isGuest = false, email = "member@escapy.app", hasPassword = true)

    @Test
    fun `a member sees the offers and the server reads their purchases again`() = runTest {
        // When
        watchSessionUseCase.sessions.emit(member)

        // Then
        assertEquals(
            expected = OffersState.Ready(offers = getPremiumOffersUseCase.offers.offers),
            actual = viewModel.uiState.value.offers,
        )
        assertEquals(expected = "https://store/subscriptions", actual = viewModel.uiState.value.manageSubscriptionsUrl)
        assertEquals(expected = listOf("refresh"), actual = refreshPremiumUseCase.calls)
    }

    @Test
    fun `a guest is sent to link an account and the store is never reached`() = runTest {
        // When
        watchSessionUseCase.sessions.emit(Session.SignedIn(userId = "guest", isGuest = true))

        // Then
        assertEquals(expected = true, actual = viewModel.uiState.value.isGuest)
        assertEquals(expected = emptyList(), actual = getPremiumOffersUseCase.calls)
        assertEquals(expected = emptyList(), actual = refreshPremiumUseCase.calls)
    }

    @Test
    fun `a guest who links an account comes back to the offers`() = runTest {
        // Given
        watchSessionUseCase.sessions.emit(Session.SignedIn(userId = "guest", isGuest = true))

        // When
        watchSessionUseCase.sessions.emit(Session.SignedIn(userId = "guest", isGuest = false, email = "guest@escapy.app", hasPassword = true))

        // Then
        assertEquals(expected = listOf("offers"), actual = getPremiumOffersUseCase.calls)
    }

    @Test
    fun `the premium comes from the profile and ends with its time`() = runTest {
        // Given
        watchSessionUseCase.sessions.emit(member)
        val until = Instant.parse("2027-01-07T10:00:00Z")

        // When
        watchProfileUseCase.profiles.emit(Profile(username = "Player_ABC234", avatarId = 7, premiumUntil = until))

        // Then
        assertEquals(expected = until, actual = viewModel.uiState.value.premiumUntil)

        // When
        watchProfileUseCase.profiles.emit(
            Profile(username = "Player_ABC234", avatarId = 7, premiumUntil = Instant.parse("2026-12-07T09:00:00Z")),
        )

        // Then
        assertNull(viewModel.uiState.value.premiumUntil)
    }

    @Test
    fun `a build that sells nothing says so rather than failing`() = runTest {
        // Given
        getPremiumOffersUseCase.failure = PurchasesUnavailableException()

        // When
        watchSessionUseCase.sessions.emit(member)

        // Then
        assertEquals(expected = OffersState.Unavailable, actual = viewModel.uiState.value.offers)
    }

    @Test
    fun `offers that fail to load load again on retry`() = runTest {
        // Given
        getPremiumOffersUseCase.failure = NetworkUnavailableException()
        watchSessionUseCase.sessions.emit(member)
        assertEquals(expected = OffersState.Failed, actual = viewModel.uiState.value.offers)
        getPremiumOffersUseCase.failure = null

        // When
        viewModel.onRetryClicked()

        // Then
        assertTrue(viewModel.uiState.value.offers is OffersState.Ready)
    }

    @Test
    fun `a purchase waits for the store then thanks the member`() = runTest {
        // Given
        watchSessionUseCase.sessions.emit(member)
        val gate = CompletableDeferred<Unit>()
        buyPremiumUseCase.gate = gate

        // When
        viewModel.onBuyClicked(plan = PremiumPlan.MONTHLY)

        // Then
        assertEquals(expected = PremiumPlan.MONTHLY, actual = viewModel.uiState.value.buyingPlan)

        // When
        viewModel.onBuyClicked(plan = PremiumPlan.YEARLY)
        gate.complete(Unit)

        // Then
        assertEquals(expected = listOf("MONTHLY"), actual = buyPremiumUseCase.calls)
        assertEquals(expected = PremiumEvent.ShowMessage(message = PremiumMessage.PURCHASED), actual = viewModel.event.first())
        assertNull(viewModel.uiState.value.buyingPlan)
    }

    @Test
    fun `a purchase the server reads later says the premium arrives`() = runTest {
        // Given
        watchSessionUseCase.sessions.emit(member)
        buyPremiumUseCase.refresh = PremiumRefresh.Delayed

        // When
        viewModel.onBuyClicked(plan = PremiumPlan.EVENT_PASS)

        // Then
        assertEquals(expected = PremiumEvent.ShowMessage(message = PremiumMessage.PURCHASE_ARRIVING), actual = viewModel.event.first())
    }

    @Test
    fun `a purchase closed by the user says nothing`() = runTest {
        // Given
        watchSessionUseCase.sessions.emit(member)
        buyPremiumUseCase.failure = PurchaseCancelledException()

        // When
        viewModel.onBuyClicked(plan = PremiumPlan.MONTHLY)
        // A message after it would be the first event
        restorePurchasesUseCase.refresh = PremiumRefresh.Refreshed(premiumUntil = null)
        viewModel.onRestoreClicked()

        // Then
        assertEquals(expected = PremiumEvent.ShowMessage(message = PremiumMessage.NOTHING_TO_RESTORE), actual = viewModel.event.first())
    }

    @Test
    fun `a payment the store waits for is told`() = runTest {
        // Given
        watchSessionUseCase.sessions.emit(member)
        buyPremiumUseCase.failure = PurchasePendingException()

        // When
        viewModel.onBuyClicked(plan = PremiumPlan.YEARLY)

        // Then
        assertEquals(expected = PremiumEvent.ShowMessage(message = PremiumMessage.PENDING), actual = viewModel.event.first())
    }

    @Test
    fun `restored purchases say the premium is back`() = runTest {
        // Given
        watchSessionUseCase.sessions.emit(member)
        restorePurchasesUseCase.refresh = PremiumRefresh.Refreshed(premiumUntil = Instant.parse("2027-01-07T10:00:00Z"))

        // When
        viewModel.onRestoreClicked()

        // Then
        assertEquals(expected = PremiumEvent.ShowMessage(message = PremiumMessage.RESTORED), actual = viewModel.event.first())
        assertEquals(expected = false, actual = viewModel.uiState.value.isRestoring)
    }
}
