package fr.skyle.escapy.domain.usecase.scenario

import fr.skyle.escapy.domain.model.KeptScenarios
import kotlinx.coroutines.flow.Flow

/**
 * The scenarios of the user still kept, the latest changed first, and whether they are premium, then
 * each change of either.
 */
interface WatchScenariosUseCase {
    operator fun invoke(): Flow<KeptScenarios>
}
