package fr.skyle.escapy.domain.usecase.game

import fr.skyle.escapy.data.exception.NetworkUnavailableException as DataNetworkUnavailableException
import fr.skyle.escapy.data.model.StoredSession
import fr.skyle.escapy.domain.exception.NetworkUnavailableException
import fr.skyle.escapy.domain.fake.FakeGameRepository
import fr.skyle.escapy.domain.fake.FakeSessionRepository
import fr.skyle.escapy.domain.fake.storedGameEntry
import fr.skyle.escapy.domain.model.GameResult
import fr.skyle.escapy.domain.model.GameStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class WatchMyGamesUseCaseImplTest {

    private val sessionRepository = FakeSessionRepository()
    private val gameRepository = FakeGameRepository()

    private val watchMyGamesUseCase = WatchMyGamesUseCaseImpl(
        sessionRepository = sessionRepository,
        gameRepository = gameRepository,
    )

    private fun signedIn(userId: String) =
        StoredSession.SignedIn(userId = userId, isAnonymous = true, email = null, hasPassword = false)

    @Test
    fun `the games of the signed-in user tell which ones they run`() = runTest {
        // Given
        sessionRepository.sessions = flowOf(signedIn(userId = "master"))
        gameRepository.gamesOf = flowOf(
            listOf(storedGameEntry(gameId = "own", isMaster = true), storedGameEntry(gameId = "other", isMaster = false, status = "RUNNING")),
        )

        // When
        val games = watchMyGamesUseCase().first()

        // Then
        assertEquals(expected = listOf("watchGamesOf:master"), actual = gameRepository.calls)
        assertTrue(games[0].isMaster)
        assertFalse(games[1].isMaster)
        assertEquals(expected = GameStatus.WAITING, actual = games[0].status)
        assertEquals(expected = GameStatus.RUNNING, actual = games[1].status)
    }

    @Test
    fun `a game tells its duration and its players unknown in an older entry`() = runTest {
        // Given
        sessionRepository.sessions = flowOf(signedIn(userId = "master"))
        gameRepository.gamesOf = flowOf(
            listOf(
                storedGameEntry(gameId = "new", isMaster = true, durationMinutes = 60, playerCount = 3),
                storedGameEntry(gameId = "old", isMaster = false),
            ),
        )

        // When
        val games = watchMyGamesUseCase().first()

        // Then
        assertEquals(expected = 60, actual = games[0].durationMinutes)
        assertEquals(expected = 3, actual = games[0].playerCount)
        assertEquals(expected = null, actual = games[1].playerCount)
    }

    @Test
    fun `a finished game tells its result and when it ended and an older entry neither`() = runTest {
        // Given
        sessionRepository.sessions = flowOf(signedIn(userId = "master"))
        gameRepository.gamesOf = flowOf(
            listOf(
                storedGameEntry(gameId = "kept", isMaster = true, status = "FINISHED", result = "TIME_UP", finishedAtMs = 1_796_000_000_000),
                storedGameEntry(gameId = "old", isMaster = false, status = "FINISHED"),
            ),
        )

        // When
        val games = watchMyGamesUseCase().first()

        // Then
        assertEquals(expected = GameResult.TIME_UP, actual = games[0].result)
        assertEquals(expected = Instant.fromEpochMilliseconds(1_796_000_000_000), actual = games[0].finishedAt)
        assertEquals(expected = null, actual = games[1].result)
        assertEquals(expected = null, actual = games[1].finishedAt)
    }

    @Test
    fun `a signed-out user has no game`() = runTest {
        // Given
        sessionRepository.sessions = flowOf(StoredSession.SignedOut)

        // When
        val games = watchMyGamesUseCase().toList()

        // Then
        assertEquals(expected = listOf(emptyList()), actual = games)
    }

    @Test
    fun `a failure to read is told in the terms of the domain`() = runTest {
        // Given
        sessionRepository.sessions = flowOf(signedIn(userId = "master"))
        gameRepository.gamesOf = flow { throw DataNetworkUnavailableException() }

        // When / Then
        assertFailsWith<NetworkUnavailableException> {
            watchMyGamesUseCase().first()
        }
    }
}
