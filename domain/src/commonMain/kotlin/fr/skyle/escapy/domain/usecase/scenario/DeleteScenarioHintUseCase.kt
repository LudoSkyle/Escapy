package fr.skyle.escapy.domain.usecase.scenario

/** Removes a hint of a scenario of the user, and its image; the games already created keep their copy. */
interface DeleteScenarioHintUseCase {
    suspend operator fun invoke(scenarioId: String, hintId: String)
}
