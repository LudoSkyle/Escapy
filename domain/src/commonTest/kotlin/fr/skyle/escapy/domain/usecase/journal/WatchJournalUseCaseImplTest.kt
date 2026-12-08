package fr.skyle.escapy.domain.usecase.journal

import fr.skyle.escapy.data.exception.AccessDeniedException
import fr.skyle.escapy.data.model.StoredSession
import fr.skyle.escapy.domain.fake.FakeJournalRepository
import fr.skyle.escapy.domain.fake.FakeSessionRepository
import fr.skyle.escapy.domain.fake.storedJournalEntry
import fr.skyle.escapy.domain.model.JournalEvent
import fr.skyle.escapy.domain.model.JournalUser
import fr.skyle.escapy.domain.model.UnlockCause
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class WatchJournalUseCaseImplTest {

    private val journalRepository = FakeJournalRepository()

    private val watchJournalUseCase = WatchJournalUseCaseImpl(
        sessionRepository = FakeSessionRepository().apply {
            sessions = flowOf(StoredSession.SignedIn(userId = "master", isAnonymous = true, email = null, hasPassword = false))
        },
        journalRepository = journalRepository,
    )

    @Test
    fun `the game master reads the answers and the unlocks with why and the validations in their order`() = runTest {
        // Given
        journalRepository.journal = flowOf(
            listOf(
                storedJournalEntry(id = "4", type = "MISSION_VALIDATED", userId = "master"),
                storedJournalEntry(id = "3", type = "MISSION_UNLOCKED", cause = "CHAT_KEYWORD", userId = "player", keyword = "escalier"),
                storedJournalEntry(id = "2", type = "MISSION_UNLOCKED", cause = "AFTER_MISSION", afterMissionTitle = "La porte"),
                storedJournalEntry(id = "1", type = "ANSWER", userId = "player", answer = "1234", correct = false),
            ),
        )

        // When
        val entries = watchJournalUseCase(gameId = "game").toList().single()

        // Then
        val player = JournalUser(userId = "player", username = "Name of player", isCurrentUser = false)
        assertEquals(
            expected = listOf(
                JournalEvent.Validated(user = JournalUser(userId = "master", username = "Name of master", isCurrentUser = true)),
                JournalEvent.Unlocked(cause = UnlockCause.ChatKeyword(user = player, keyword = "escalier")),
                JournalEvent.Unlocked(cause = UnlockCause.AfterMission(missionTitle = "La porte")),
                JournalEvent.Answer(user = player, answer = "1234", isCorrect = false),
            ),
            actual = entries.map { entry -> entry.event },
        )
        assertEquals(expected = 1_000L, actual = entries.first().atMs)
    }

    @Test
    fun `the game master reads who scanned a QR code and what it did`() = runTest {
        // Given
        journalRepository.journal = flowOf(
            listOf(
                storedJournalEntry(id = "1", type = "QR_SCANNED", userId = "player"),
                storedJournalEntry(id = "0", type = "MISSION_UNLOCKED", cause = "QR_SCAN", userId = "player"),
            ),
        )

        // When
        val entries = watchJournalUseCase(gameId = "game").toList().single()

        // Then
        val player = JournalUser(userId = "player", username = "Name of player", isCurrentUser = false)
        assertEquals(
            expected = listOf(JournalEvent.QrScanned(user = player), JournalEvent.Unlocked(cause = UnlockCause.QrScan(user = player))),
            actual = entries.map { entry -> entry.event },
        )
    }

    @Test
    fun `the game master reads a mission closed when its attempts ran out`() = runTest {
        // Given
        journalRepository.journal = flowOf(listOf(storedJournalEntry(id = "0", type = "MISSION_CLOSED")))

        // When
        val entries = watchJournalUseCase(gameId = "game").toList().single()

        // Then
        assertEquals(expected = listOf<JournalEvent>(JournalEvent.Closed), actual = entries.map { entry -> entry.event })
    }

    @Test
    fun `an entry of an unknown kind is left out`() = runTest {
        // Given
        journalRepository.journal = flowOf(
            listOf(
                storedJournalEntry(id = "2", type = "HINT_SENT"),
                storedJournalEntry(id = "1", type = "MISSION_UNLOCKED", cause = "SOMETHING_NEW"),
                storedJournalEntry(id = "0", type = "MISSION_UNLOCKED", cause = "MANUAL"),
            ),
        )

        // When
        val entries = watchJournalUseCase(gameId = "game").toList().single()

        // Then
        assertEquals(expected = listOf("0"), actual = entries.map { entry -> entry.id })
    }

    @Test
    fun `a journal that can no longer be read ends without an error`() = runTest {
        // Given
        journalRepository.journal = flow {
            emit(listOf(storedJournalEntry(id = "0", type = "MISSION_UNLOCKED", cause = "ON_START")))
            throw AccessDeniedException()
        }

        // When
        val emissions = watchJournalUseCase(gameId = "game").toList()

        // Then
        assertEquals(expected = 1, actual = emissions.size)
    }
}
