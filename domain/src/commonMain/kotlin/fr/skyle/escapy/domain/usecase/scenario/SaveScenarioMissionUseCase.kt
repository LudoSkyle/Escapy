package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.domain.model.MissionDraft

/**
 * Creates or changes a mission of a scenario of the user, checked as the mission of a game; returns
 * its id. Throws InvalidMissionException (checked before the call), TooManyMissionsException,
 * ScenarioNotFoundException, NetworkUnavailableException.
 */
interface SaveScenarioMissionUseCase {
    suspend operator fun invoke(scenarioId: String, draft: MissionDraft): String
}
