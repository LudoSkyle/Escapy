package fr.skyle.escapy.data.repository.journal.api

import fr.skyle.escapy.data.model.StoredJournalEntry
import kotlinx.coroutines.flow.Flow

interface JournalRepository {

    /**
     * The latest entries of the journal of a game, the newest first, then each change. For its game
     * master only: the rules refuse anyone else, and a refused observation delays the others on
     * Android.
     */
    fun watchJournal(gameId: String): Flow<List<StoredJournalEntry>>
}
