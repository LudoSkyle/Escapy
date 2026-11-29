package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.domain.model.Scenario
import kotlinx.coroutines.flow.Flow

/** The scenarios of the user still kept, the latest changed first, then each change. */
interface WatchScenariosUseCase {
    operator fun invoke(): Flow<List<Scenario>>
}
