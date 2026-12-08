package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.data.model.StoredCharacter
import fr.skyle.escapy.data.repository.scenario.api.ScenarioRepository
import fr.skyle.escapy.domain.exception.InvalidScenarioException
import fr.skyle.escapy.domain.mapper.withDomainExceptions
import fr.skyle.escapy.domain.model.ScenarioDraft
import fr.skyle.escapy.domain.usecase.newId
import fr.skyle.escapy.domain.validation.ScenarioRules

internal class SaveScenarioUseCaseImpl(
    private val scenarioRepository: ScenarioRepository,
) : SaveScenarioUseCase {

    override suspend fun invoke(draft: ScenarioDraft): String {
        if (!ScenarioRules.isValid(draft)) throw InvalidScenarioException()
        val scenarioId = draft.scenarioId ?: newId()
        withDomainExceptions {
            scenarioRepository.saveScenario(
                scenarioId = scenarioId,
                title = draft.title.trim(),
                durationMinutes = draft.durationMinutes,
                intro = draft.intro.trim(),
                hintLimit = draft.hintLimit,
                introSound = draft.introSound,
                epilogueWon = draft.epilogueWon.trim(),
                epilogueLost = draft.epilogueLost.trim(),
                character = draft.character?.let { character ->
                    StoredCharacter(name = ScenarioRules.cleanCharacterName(character.name), avatarId = character.avatarId)
                },
            )
        }
        return scenarioId
    }
}
