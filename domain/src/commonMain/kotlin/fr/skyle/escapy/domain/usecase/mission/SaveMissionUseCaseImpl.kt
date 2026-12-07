package fr.skyle.escapy.domain.usecase.mission

import fr.skyle.escapy.data.repository.mission.api.MissionRepository
import fr.skyle.escapy.domain.exception.InvalidMissionException
import fr.skyle.escapy.domain.mapper.triggerKeywords
import fr.skyle.escapy.domain.mapper.triggerMissionId
import fr.skyle.escapy.domain.mapper.triggerType
import fr.skyle.escapy.domain.mapper.withDomainExceptions
import fr.skyle.escapy.domain.model.MissionDraft
import fr.skyle.escapy.domain.usecase.newId
import fr.skyle.escapy.domain.validation.MissionRules

internal class SaveMissionUseCaseImpl(
    private val missionRepository: MissionRepository,
) : SaveMissionUseCase {

    override suspend fun invoke(gameId: String, draft: MissionDraft): String {
        if (!MissionRules.isValid(draft)) throw InvalidMissionException()
        val missionId = draft.missionId ?: newId()
        withDomainExceptions {
            missionRepository.saveMission(
                gameId = gameId,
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
