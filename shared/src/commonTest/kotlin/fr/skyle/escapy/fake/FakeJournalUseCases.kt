package fr.skyle.escapy.fake

import fr.skyle.escapy.domain.model.JournalEntry
import fr.skyle.escapy.domain.model.JournalEvent
import fr.skyle.escapy.domain.model.JournalUser
import fr.skyle.escapy.domain.usecase.journal.WatchJournalUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

class FakeWatchJournalUseCase : WatchJournalUseCase {

    val journal = MutableSharedFlow<List<JournalEntry>>()

    /** The games whose journal was asked for. */
    val calls = mutableListOf<String>()

    override fun invoke(gameId: String): Flow<List<JournalEntry>> {
        calls += gameId
        return journal
    }
}

fun answerEntry(id: String, answer: String = "1234", isCorrect: Boolean = false): JournalEntry =
    JournalEntry(
        id = id,
        atMs = 1_000L,
        missionId = "safe",
        missionTitle = "Le coffre",
        event = JournalEvent.Answer(
            user = JournalUser(userId = "player", username = "Name of player", isCurrentUser = false),
            answer = answer,
            isCorrect = isCorrect,
        ),
    )
