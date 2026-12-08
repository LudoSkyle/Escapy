package fr.skyle.escapy.domain.usecase.premium

import fr.skyle.escapy.domain.usecase.profile.WatchProfileUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchPremiumUseCaseImpl(
    private val watchProfileUseCase: WatchProfileUseCase,
    private val refreshPremiumUseCase: RefreshPremiumUseCase,
    private val clock: Clock,
) : WatchPremiumUseCase {

    override fun invoke(userId: String) =
        watchProfileUseCase(userId = userId)
            .map { profile -> profile?.premiumUntil }
            .distinctUntilChanged()
            .transformLatest { until ->
                if (until != null && until > clock.now()) {
                    emit(until)
                    delay(until - clock.now())
                }
                emit(null)
                // The profile changes if the server finds a renewal, and this starts over with it
                if (until != null) refreshQuietly()
            }

    private suspend fun refreshQuietly() {
        try {
            refreshPremiumUseCase()
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            // Nothing to show: the notification of the renewal, if any, writes it a little later
        }
    }
}
