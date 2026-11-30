package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.domain.model.Scenario
import kotlinx.coroutines.flow.Flow

/** A scenario of the user, then each change; null once deleted, expired or not theirs. */
interface WatchScenarioUseCase {
    operator fun invoke(scenarioId: String): Flow<Scenario?>
}
