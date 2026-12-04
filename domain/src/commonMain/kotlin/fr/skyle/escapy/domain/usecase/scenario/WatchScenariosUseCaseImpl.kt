package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.data.model.StoredSession
import fr.skyle.escapy.data.repository.profile.api.ProfileRepository
import fr.skyle.escapy.data.repository.scenario.api.ScenarioRepository
import fr.skyle.escapy.data.repository.session.api.SessionRepository
import fr.skyle.escapy.domain.mapper.toDomainException
import fr.skyle.escapy.domain.mapper.toScenario
import fr.skyle.escapy.domain.model.KeptScenarios
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchScenariosUseCaseImpl(
    private val sessionRepository: SessionRepository,
    private val scenarioRepository: ScenarioRepository,
    private val profileRepository: ProfileRepository,
    private val clock: Clock,
) : WatchScenariosUseCase {

    override fun invoke(): Flow<KeptScenarios> =
        sessionRepository.watchSession()
            .filterIsInstance<StoredSession.SignedIn>()
            .map { session -> session.userId }
            .distinctUntilChanged()
            .flatMapLatest { userId ->
                combine(
                    scenarioRepository.watchScenarios(ownerId = userId),
                    profileRepository.watchProfile(userId = userId),
                ) { stored, profile ->
                    // The TTL deletes an expired scenario late, and a premium ends a little after its
                    // time: by the clock of the device, which only shows them, the server deciding
                    val nowMs = clock.now().toEpochMilliseconds()
                    KeptScenarios(
                        scenarios = stored.map { scenario -> scenario.toScenario(currentUserId = userId) }
                            .filter { scenario -> scenario.expiresAt?.let { expiresAt -> expiresAt.toEpochMilliseconds() > nowMs } ?: false },
                        isPremium = profile?.premiumUntilMs?.let { untilMs -> untilMs > nowMs } ?: false,
                    )
                }
            }
            .catch { exception -> throw exception.toDomainException() }
}
