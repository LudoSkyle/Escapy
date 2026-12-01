package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.domain.model.HintTrigger

/**
 * Sets what sends a hint of a scenario on its own in the games made from it, or nothing ([trigger]
 * null): the game master sends it by hand. Throws InvalidHintException for an unknown trigger or one
 * the server refuses, HintNotFoundException, ScenarioNotFoundException, NetworkUnavailableException.
 */
interface SaveScenarioHintTriggerUseCase {
    suspend operator fun invoke(scenarioId: String, hintId: String, trigger: HintTrigger?)
}
