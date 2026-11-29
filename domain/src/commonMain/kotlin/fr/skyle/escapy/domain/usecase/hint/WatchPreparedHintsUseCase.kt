package fr.skyle.escapy.domain.usecase.hint

import fr.skyle.escapy.domain.model.PreparedHint
import kotlinx.coroutines.flow.Flow

/**
 * The hints prepared in the scenario of a game, in their order, then each change: for its game master
 * only, who alone may read them. Ends once the user can no longer read the game.
 */
interface WatchPreparedHintsUseCase {
    operator fun invoke(gameId: String): Flow<List<PreparedHint>>
}
