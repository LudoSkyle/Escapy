package fr.skyle.escapy.ui.screen.premium.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import fr.skyle.escapy.domain.exception.AlreadyPurchasedException
import fr.skyle.escapy.domain.exception.GuestPurchaseException
import fr.skyle.escapy.domain.exception.NetworkUnavailableException
import fr.skyle.escapy.domain.exception.PurchaseCancelledException
import fr.skyle.escapy.domain.exception.PurchasePendingException
import fr.skyle.escapy.domain.exception.PurchasesUnavailableException
import fr.skyle.escapy.domain.model.PremiumOffer
import fr.skyle.escapy.domain.model.PremiumPlan
import fr.skyle.escapy.domain.model.PremiumRefresh
import fr.skyle.escapy.domain.model.Session
import fr.skyle.escapy.domain.usecase.premium.BuyPremiumUseCase
import fr.skyle.escapy.domain.usecase.premium.GetPremiumOffersUseCase
import fr.skyle.escapy.domain.usecase.premium.RefreshPremiumUseCase
import fr.skyle.escapy.domain.usecase.premium.RestorePurchasesUseCase
import fr.skyle.escapy.domain.usecase.profile.WatchProfileUseCase
import fr.skyle.escapy.domain.usecase.session.WatchSessionUseCase
import fr.skyle.escapy.ui.screen.premium.ui.model.PremiumMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * The premium (ADR-0007): until when it lasts, read in the profile the server writes, never from a
 * purchase; the offers of the store, to a member only; restoring the purchases. A guest is sent to
 * link an account first, and the store is never reached for them.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PremiumViewModel(
    private val watchSessionUseCase: WatchSessionUseCase,
    private val watchProfileUseCase: WatchProfileUseCase,
    private val getPremiumOffersUseCase: GetPremiumOffersUseCase,
    private val buyPremiumUseCase: BuyPremiumUseCase,
    private val restorePurchasesUseCase: RestorePurchasesUseCase,
    private val refreshPremiumUseCase: RefreshPremiumUseCase,
    private val clock: Clock,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PremiumUIState())
    val uiState: StateFlow<PremiumUIState> = _uiState.asStateFlow()

    private val _event = Channel<PremiumEvent>(Channel.BUFFERED)
    val event = _event.receiveAsFlow()

    // The member the offers were loaded for: a guest who links an account comes back a member
    private var memberId: String? = null

    init {
        viewModelScope.launch {
            watchSessionUseCase()
                .flatMapLatest { session ->
                    if (session is Session.SignedIn) {
                        _uiState.update { uiState ->
                            uiState.copy(isGuest = session.isGuest)
                        }
                        if (!session.isGuest && memberId != session.userId) {
                            memberId = session.userId
                            onMemberShown()
                        }
                        watchProfileUseCase(userId = session.userId)
                    } else {
                        emptyFlow()
                    }
                }
                .catch { exception ->
                    Logger.e(throwable = exception) { "Failed to read the premium" }
                }
                .collect { profile ->
                    _uiState.update { uiState ->
                        // A premium whose time has passed is over, even before the server ends it
                        uiState.copy(premiumUntil = profile?.premiumUntil?.takeIf { until -> until > clock.now() })
                    }
                }
        }
    }

    private fun onMemberShown() {
        // A renewal or a refund may not have reached the server yet: it reads the purchases again,
        // and the profile watched shows what it writes
        viewModelScope.launch {
            try {
                refreshPremiumUseCase()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { "Failed to refresh the premium" }
            }
        }
        loadOffers()
    }

    fun onRetryClicked() {
        loadOffers()
    }

    private fun loadOffers() {
        viewModelScope.launch {
            _uiState.update { uiState ->
                uiState.copy(offers = OffersState.Loading)
            }

            val offers = try {
                val premiumOffers = getPremiumOffersUseCase()
                _uiState.update { uiState ->
                    uiState.copy(manageSubscriptionsUrl = premiumOffers.manageSubscriptionsUrl)
                }
                OffersState.Ready(offers = premiumOffers.offers)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: PurchasesUnavailableException) {
                OffersState.Unavailable
            } catch (exception: GuestPurchaseException) {
                OffersState.Unavailable
            } catch (exception: Exception) {
                Logger.w(throwable = exception) { "Failed to load the offers of the premium" }
                OffersState.Failed
            }

            _uiState.update { uiState ->
                uiState.copy(offers = offers)
            }
        }
    }

    fun onBuyClicked(plan: PremiumPlan) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { uiState ->
                uiState.copy(buyingPlan = plan)
            }

            try {
                val message = when (val refresh = buyPremiumUseCase(plan = plan)) {
                    is PremiumRefresh.Refreshed -> if (refresh.premiumUntil != null) {
                        PremiumMessage.PURCHASED
                    } else {
                        PremiumMessage.PURCHASE_ARRIVING
                    }
                    PremiumRefresh.Delayed -> PremiumMessage.PURCHASE_ARRIVING
                }
                _event.send(PremiumEvent.ShowMessage(message = message))
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: PurchaseCancelledException) {
                // The user closed the store: nothing to say
            } catch (exception: Exception) {
                _event.send(PremiumEvent.ShowMessage(message = exception.toPremiumMessage(action = "buy the premium")))
            } finally {
                _uiState.update { uiState ->
                    uiState.copy(buyingPlan = null)
                }
            }
        }
    }

    fun onRestoreClicked() {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { uiState ->
                uiState.copy(isRestoring = true)
            }

            try {
                val message = when (val refresh = restorePurchasesUseCase()) {
                    is PremiumRefresh.Refreshed -> if (refresh.premiumUntil != null) {
                        PremiumMessage.RESTORED
                    } else {
                        PremiumMessage.NOTHING_TO_RESTORE
                    }
                    PremiumRefresh.Delayed -> PremiumMessage.RESTORE_ARRIVING
                }
                _event.send(PremiumEvent.ShowMessage(message = message))
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: PurchaseCancelledException) {
                // Nothing to say
            } catch (exception: Exception) {
                _event.send(PremiumEvent.ShowMessage(message = exception.toPremiumMessage(action = "restore the purchases")))
            } finally {
                _uiState.update { uiState ->
                    uiState.copy(isRestoring = false)
                }
            }
        }
    }

    private fun Exception.toPremiumMessage(action: String): PremiumMessage =
        when (this) {
            is PurchasePendingException -> PremiumMessage.PENDING
            is AlreadyPurchasedException -> PremiumMessage.ALREADY_PURCHASED
            is PurchasesUnavailableException -> PremiumMessage.UNAVAILABLE
            is NetworkUnavailableException -> PremiumMessage.NETWORK
            else -> {
                Logger.e(throwable = this) { "Failed to $action" }
                PremiumMessage.FAILED
            }
        }

    data class PremiumUIState(
        // Null until the session is read
        val isGuest: Boolean? = null,
        // Until when the premium lasts, null for none
        val premiumUntil: Instant? = null,
        val offers: OffersState = OffersState.Loading,
        val manageSubscriptionsUrl: String? = null,
        val buyingPlan: PremiumPlan? = null,
        val isRestoring: Boolean = false,
    ) {
        val isPremium: Boolean
            get() = premiumUntil != null

        // One purchase or restoration at a time
        val isBusy: Boolean
            get() = buyingPlan != null || isRestoring
    }

    sealed interface OffersState {
        data object Loading : OffersState
        data class Ready(val offers: List<PremiumOffer>) : OffersState
        // This version of the app or this phone sells nothing
        data object Unavailable : OffersState
        data object Failed : OffersState
    }

    sealed interface PremiumEvent {
        data class ShowMessage(val message: PremiumMessage) : PremiumEvent
    }
}
