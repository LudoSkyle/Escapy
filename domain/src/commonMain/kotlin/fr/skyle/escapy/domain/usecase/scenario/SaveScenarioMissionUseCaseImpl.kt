package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.data.repository.scenario.api.ScenarioRepository
import fr.skyle.escapy.domain.exception.InvalidMissionException
import fr.skyle.escapy.domain.mapper.triggerKeywords
import fr.skyle.escapy.domain.mapper.triggerMissionId
import fr.skyle.escapy.domain.mapper.triggerType
import fr.skyle.escapy.domain.mapper.withDomainExceptions
import fr.skyle.escapy.domain.model.MissionDraft
import fr.skyle.escapy.domain.usecase.newId
import fr.skyle.escapy.domain.validation.MissionRules

internal class SaveScenarioMissionUseCaseImpl(
    private val scenarioRepository: ScenarioRepository,
) : SaveScenarioMissionUseCase {

    override suspend fun invoke(scenarioId: String, draft: MissionDraft): String {
        if (!MissionRules.isValid(draft)) throw InvalidMissionException()
        val missionId = draft.missionId ?: newId()
        withDomainExceptions {
            scenarioRepository.saveScenarioMission(
                scenarioId = scenarioId,
                missionId = missionId,
                title = draft.title.trim(),
                statement = draft.statement.trim(),
                type = draft.type.name,
                answers = MissionRules.answersOf(draft),
                triggerType = draft.triggerType,
                triggerMissionId = draft.triggerMissionId,
                triggerKeywords = draft.triggerKeywords,
                isFinal = draft.isFinal,
                maxAttempts = MissionRules.maxAttemptsOf(draft),
            )
        }
        return missionId
    }
}
