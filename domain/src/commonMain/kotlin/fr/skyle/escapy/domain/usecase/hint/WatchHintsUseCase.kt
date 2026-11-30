package fr.skyle.escapy.domain.usecase.hint

import fr.skyle.escapy.domain.model.Hint
import kotlinx.coroutines.flow.Flow

/**
 * The hints of a game, the newest first, then each change, for every member. Ends once the user can
 * no longer read the game: the game itself tells why.
 */
interface WatchHintsUseCase {
    operator fun invoke(gameId: String): Flow<List<Hint>>
}
