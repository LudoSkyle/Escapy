package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.data.exception.AccessDeniedException
import fr.skyle.escapy.data.model.StoredSession
import fr.skyle.escapy.data.repository.scenario.api.ScenarioRepository
import fr.skyle.escapy.data.repository.session.api.SessionRepository
import fr.skyle.escapy.domain.mapper.toDomainException
import fr.skyle.escapy.domain.mapper.toScenario
import fr.skyle.escapy.domain.model.Scenario
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchScenarioUseCaseImpl(
    private val sessionRepository: SessionRepository,
    private val scenarioRepository: ScenarioRepository,
    private val clock: Clock,
) : WatchScenarioUseCase {

    override fun invoke(scenarioId: String): Flow<Scenario?> =
        sessionRepository.watchSession()
            .filterIsInstance<StoredSession.SignedIn>()
            .map { session -> session.userId }
            .distinctUntilChanged()
            .flatMapLatest { userId ->
                scenarioRepository.watchScenario(scenarioId = scenarioId)
                    .map { stored ->
                        stored?.toScenario(currentUserId = userId)
                            ?.takeIf { scenario -> scenario.expiresAt?.let { expiresAt -> expiresAt > clock.now() } ?: false }
                    }
                    // The scenario of another user is none for this one
                    .catch { exception -> if (exception is AccessDeniedException) emit(null) else throw exception }
            }
            .catch { exception -> throw exception.toDomainException() }
}
