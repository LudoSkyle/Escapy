package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.domain.model.HintTrigger

/**
 * Sets the settings of a hint of a scenario, for the games made from it: the mission it helps with
 * ([missionId], whose hints are its tiers), and what sends it on its own ([trigger]); each maybe none,
 * the game master then sending it by hand. Throws InvalidHintException for an unknown trigger or
 * settings the server refuses, HintNotFoundException, ScenarioNotFoundException,
 * NetworkUnavailableException.
 */
interface SaveScenarioHintSettingsUseCase {
    suspend operator fun invoke(scenarioId: String, hintId: String, missionId: String?, trigger: HintTrigger?)
}
