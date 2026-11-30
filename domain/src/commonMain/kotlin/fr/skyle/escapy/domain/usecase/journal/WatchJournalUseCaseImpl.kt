package fr.skyle.escapy.domain.usecase.journal

import fr.skyle.escapy.data.exception.AccessDeniedException
import fr.skyle.escapy.data.model.StoredSession
import fr.skyle.escapy.data.repository.journal.api.JournalRepository
import fr.skyle.escapy.data.repository.session.api.SessionRepository
import fr.skyle.escapy.domain.mapper.toDomainException
import fr.skyle.escapy.domain.mapper.toJournalEntry
import fr.skyle.escapy.domain.model.JournalEntry
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchJournalUseCaseImpl(
    private val sessionRepository: SessionRepository,
    private val journalRepository: JournalRepository,
) : WatchJournalUseCase {

    override fun invoke(gameId: String): Flow<List<JournalEntry>> =
        sessionRepository.watchSession()
            .filterIsInstance<StoredSession.SignedIn>()
            .map { session -> session.userId }
            .distinctUntilChanged()
            .flatMapLatest { userId ->
                journalRepository.watchJournal(gameId = gameId)
                    // An entry of a kind this version does not know is left out
                    .map { stored -> stored.mapNotNull { entry -> entry.toJournalEntry(currentUserId = userId) } }
                    // A refusal is no error here: the game tells the user why they lost it
                    .catch { exception -> if (exception !is AccessDeniedException) throw exception }
            }
            .catch { exception -> throw exception.toDomainException() }
}
