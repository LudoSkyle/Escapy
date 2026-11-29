package fr.skyle.escapy.domain.usecase.scenario

/** Deletes a mission of a scenario of the user; those that followed it are unlocked by hand from then on. */
interface DeleteScenarioMissionUseCase {
    suspend operator fun invoke(scenarioId: String, missionId: String)
}
