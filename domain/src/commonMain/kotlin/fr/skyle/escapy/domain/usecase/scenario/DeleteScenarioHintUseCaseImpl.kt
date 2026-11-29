package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.data.repository.scenario.api.ScenarioRepository
import fr.skyle.escapy.domain.mapper.withDomainExceptions

internal class DeleteScenarioHintUseCaseImpl(
    private val scenarioRepository: ScenarioRepository,
) : DeleteScenarioHintUseCase {

    override suspend fun invoke(scenarioId: String, hintId: String) =
        withDomainExceptions { scenarioRepository.deleteScenarioHint(scenarioId = scenarioId, hintId = hintId) }
}
