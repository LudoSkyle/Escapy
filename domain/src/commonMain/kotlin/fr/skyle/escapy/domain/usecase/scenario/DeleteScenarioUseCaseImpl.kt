package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.data.repository.scenario.api.ScenarioRepository
import fr.skyle.escapy.domain.mapper.withDomainExceptions

internal class DeleteScenarioUseCaseImpl(
    private val scenarioRepository: ScenarioRepository,
) : DeleteScenarioUseCase {

    override suspend fun invoke(scenarioId: String) =
        withDomainExceptions { scenarioRepository.deleteScenario(scenarioId = scenarioId) }
}
