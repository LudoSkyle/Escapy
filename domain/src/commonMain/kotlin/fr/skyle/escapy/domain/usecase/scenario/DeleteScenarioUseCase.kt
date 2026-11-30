package fr.skyle.escapy.domain.usecase.scenario

/** Deletes a scenario of the user; the games created from it keep their copy. */
interface DeleteScenarioUseCase {
    suspend operator fun invoke(scenarioId: String)
}
