package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.data.repository.scenario.api.ScenarioRepository
import fr.skyle.escapy.domain.mapper.withDomainExceptions

internal class DeleteScenarioMissionUseCaseImpl(
    private val scenarioRepository: ScenarioRepository,
) : DeleteScenarioMissionUseCase {

    override suspend fun invoke(scenarioId: String, missionId: String) =
        withDomainExceptions { scenarioRepository.deleteScenarioMission(scenarioId = scenarioId, missionId = missionId) }
}
