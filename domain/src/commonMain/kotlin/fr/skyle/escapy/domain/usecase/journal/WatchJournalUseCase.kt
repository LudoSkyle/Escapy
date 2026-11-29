package fr.skyle.escapy.domain.usecase.journal

import fr.skyle.escapy.domain.model.JournalEntry
import kotlinx.coroutines.flow.Flow

/**
 * The latest entries of the journal of a game, the newest first, then each change: for its game
 * master only, who alone may read it. Ends once the user can no longer read the game: the game
 * itself tells why.
 */
interface WatchJournalUseCase {
    operator fun invoke(gameId: String): Flow<List<JournalEntry>>
}
