package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.domain.model.ScenarioDraft

/**
 * Creates or changes a scenario of the user, which keeps it 48 hours more; returns its id. Throws
 * InvalidScenarioException (checked before the call), TooManyScenariosException,
 * ScenarioNotFoundException, NetworkUnavailableException.
 */
interface SaveScenarioUseCase {
    suspend operator fun invoke(draft: ScenarioDraft): String
}
