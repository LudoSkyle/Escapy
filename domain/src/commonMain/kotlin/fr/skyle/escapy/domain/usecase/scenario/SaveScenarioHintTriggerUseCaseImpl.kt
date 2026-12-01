package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.data.repository.scenario.api.ScenarioRepository
import fr.skyle.escapy.domain.exception.InvalidHintException
import fr.skyle.escapy.domain.mapper.toStoredHintTrigger
import fr.skyle.escapy.domain.mapper.withDomainExceptions
import fr.skyle.escapy.domain.model.HintTrigger

internal class SaveScenarioHintTriggerUseCaseImpl(
    private val scenarioRepository: ScenarioRepository,
) : SaveScenarioHintTriggerUseCase {

    override suspend fun invoke(scenarioId: String, hintId: String, trigger: HintTrigger?) {
        // A trigger of a newer version is kept as it is, never sent back
        if (trigger == HintTrigger.Unknown) throw InvalidHintException()
        withDomainExceptions {
            scenarioRepository.saveScenarioHintTrigger(scenarioId = scenarioId, hintId = hintId, trigger = trigger?.toStoredHintTrigger())
        }
    }
}
