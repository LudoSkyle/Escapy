package fr.skyle.escapy.data.repository.journal

import dev.gitlive.firebase.firestore.Direction
import dev.gitlive.firebase.firestore.toMilliseconds
import fr.skyle.escapy.data.document.JournalEventDocument
import fr.skyle.escapy.data.exception.FirebaseUnavailableException
import fr.skyle.escapy.data.exception.withFirestoreErrors
import fr.skyle.escapy.data.firebase.FirebaseProvider
import fr.skyle.escapy.data.firebase.FirebaseServices
import fr.skyle.escapy.data.model.StoredJournalEntry
import fr.skyle.escapy.data.repository.journal.api.JournalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class JournalRepositoryImpl(
    private val firebaseProvider: FirebaseProvider,
) : JournalRepository {

    private fun services(): FirebaseServices =
        firebaseProvider.services() ?: throw FirebaseUnavailableException()

    override fun watchJournal(gameId: String): Flow<List<StoredJournalEntry>> =
        services().firestore.collection(GAMES).document(gameId).collection(EVENTS)
            .orderBy(AT, Direction.DESCENDING)
            .limit(ENTRIES_SHOWN)
            .snapshots
            .map { snapshot ->
                snapshot.documents.map { document ->
                    val event = document.data<JournalEventDocument>()
                    StoredJournalEntry(
                        id = document.id,
                        type = event.type,
                        missionId = event.missionId,
                        missionTitle = event.missionTitle,
                        userId = event.user?.userId,
                        username = event.user?.username,
                        answer = event.answer,
                        correct = event.correct,
                        cause = event.cause,
                        afterMissionTitle = event.afterMissionTitle,
                        keyword = event.keyword,
                        atMs = event.at?.toMilliseconds()?.toLong(),
                    )
                }
            }
            .distinctUntilChanged()
            .withFirestoreErrors()

    private companion object {
        const val GAMES = "games"
        const val EVENTS = "events"
        const val AT = "at"
        const val ENTRIES_SHOWN = 300
    }
}
