package fr.skyle.escapy.data.repository.purchase

import com.revenuecat.purchases.kmp.Purchases
import com.revenuecat.purchases.kmp.PurchasesConfiguration
import com.revenuecat.purchases.kmp.ktx.awaitLogIn
import com.revenuecat.purchases.kmp.ktx.awaitOfferings
import com.revenuecat.purchases.kmp.ktx.awaitPurchase
import com.revenuecat.purchases.kmp.ktx.awaitRestore
import com.revenuecat.purchases.kmp.models.DeviceIdentifierCollectionMode
import com.revenuecat.purchases.kmp.models.PurchasesErrorCode
import com.revenuecat.purchases.kmp.models.PurchasesException
import com.revenuecat.purchases.kmp.models.PurchasesTransactionException
import fr.skyle.escapy.data.exception.PurchaseFailure
import fr.skyle.escapy.data.exception.PurchaseFailureException
import fr.skyle.escapy.data.model.StoredOffer
import fr.skyle.escapy.data.repository.purchase.api.PurchaseRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The purchases of Google Play, through RevenueCat. The SDK starts at the first call, with the uid of
 * the user, never before nor without it: a purchase made under an anonymous id of RevenueCat would be
 * one the server never reads. It finds the activity to buy from by itself (AndroidX App Startup).
 */
internal class RevenueCatPurchaseRepository(
    private val apiKey: String,
    packageName: String,
) : PurchaseRepository {

    // One call at a time sets up the SDK and its user
    private val mutex = Mutex()

    override val manageSubscriptionsUrl: String =
        "https://play.google.com/store/account/subscriptions?package=$packageName"

    override suspend fun offers(userId: String): List<StoredOffer> =
        purchaseCall {
            val offering = purchasesOf(userId).awaitOfferings().current ?: return@purchaseCall emptyList()
            offering.availablePackages.map { offer ->
                StoredOffer(id = offer.identifier, price = offer.storeProduct.price.formatted)
            }
        }

    override suspend fun purchase(userId: String, offerId: String) {
        purchaseCall {
            val purchases = purchasesOf(userId)
            val offer = purchases.awaitOfferings().current?.getPackage(offerId)
                ?: throw PurchaseFailureException(failure = PurchaseFailure.UNAVAILABLE)
            purchases.awaitPurchase(packageToPurchase = offer)
        }
    }

    override suspend fun restore(userId: String) {
        purchaseCall { purchasesOf(userId).awaitRestore() }
    }

    /** The SDK, set up for [userId]: the user of the app may have changed since the last call. */
    private suspend fun purchasesOf(userId: String): Purchases =
        mutex.withLock {
            if (!Purchases.isConfigured) {
                // It observes the lifecycle of the process: set up on the main thread
                withContext(Dispatchers.Main) {
                    Purchases.configure(
                        PurchasesConfiguration(apiKey) {
                            appUserId = userId
                            // No identifier of the device: the uid is all RevenueCat needs
                            deviceIdentifierCollectionMode = DeviceIdentifierCollectionMode.MANUAL_ONLY
                        },
                    )
                }
            }
            val purchases = Purchases.sharedInstance
            if (purchases.appUserID != userId) {
                purchases.awaitLogIn(newAppUserID = userId)
            }
            purchases
        }

    private suspend fun <T> purchaseCall(block: suspend () -> T): T =
        try {
            block()
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: PurchaseFailureException) {
            throw exception
        } catch (exception: PurchasesTransactionException) {
            throw PurchaseFailureException(
                failure = if (exception.userCancelled) PurchaseFailure.CANCELLED else exception.code.toFailure(),
                cause = exception,
            )
        } catch (exception: PurchasesException) {
            throw PurchaseFailureException(failure = exception.code.toFailure(), cause = exception)
        }

    private fun PurchasesErrorCode.toFailure(): PurchaseFailure =
        when (this) {
            PurchasesErrorCode.PurchaseCancelledError -> PurchaseFailure.CANCELLED
            PurchasesErrorCode.PaymentPendingError -> PurchaseFailure.PENDING
            PurchasesErrorCode.ProductAlreadyPurchasedError,
            PurchasesErrorCode.ReceiptAlreadyInUseError,
            PurchasesErrorCode.ReceiptInUseByOtherSubscriberError,
            -> PurchaseFailure.ALREADY_OWNED
            PurchasesErrorCode.NetworkError,
            PurchasesErrorCode.OfflineConnectionError,
            -> PurchaseFailure.NETWORK
            // No store on the phone, an account of the store that cannot buy, a catalog not set up
            PurchasesErrorCode.StoreProblemError,
            PurchasesErrorCode.PurchaseNotAllowedError,
            PurchasesErrorCode.ProductNotAvailableForPurchaseError,
            PurchasesErrorCode.ConfigurationError,
            PurchasesErrorCode.InvalidCredentialsError,
            PurchasesErrorCode.InsufficientPermissionsError,
            PurchasesErrorCode.UnsupportedError,
            -> PurchaseFailure.UNAVAILABLE
            else -> PurchaseFailure.UNKNOWN
        }
}
