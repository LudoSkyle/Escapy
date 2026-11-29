package fr.skyle.escapy.domain.fake

import fr.skyle.escapy.data.model.StoredJournalEntry
import fr.skyle.escapy.data.repository.journal.api.JournalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

class FakeJournalRepository : JournalRepository {

    var journal: Flow<List<StoredJournalEntry>> = emptyFlow()

    override fun watchJournal(gameId: String): Flow<List<StoredJournalEntry>> = journal
}

fun storedJournalEntry(
    id: String,
    type: String,
    userId: String? = null,
    answer: String? = null,
    correct: Boolean? = null,
    cause: String? = null,
    afterMissionTitle: String? = null,
    keyword: String? = null,
): StoredJournalEntry =
    StoredJournalEntry(
        id = id,
        type = type,
        missionId = "safe",
        missionTitle = "Le coffre",
        userId = userId,
        username = userId?.let { user -> "Name of $user" },
        answer = answer,
        correct = correct,
        cause = cause,
        afterMissionTitle = afterMissionTitle,
        keyword = keyword,
        atMs = 1_000L,
    )
