package fr.skyle.escapy.domain.usecase.game

import fr.skyle.escapy.data.exception.AccessDeniedException
import fr.skyle.escapy.data.model.StoredCharacter
import fr.skyle.escapy.data.model.StoredMember
import fr.skyle.escapy.data.model.StoredSession
import fr.skyle.escapy.domain.fake.FakeGameRepository
import fr.skyle.escapy.domain.fake.FakeSessionRepository
import fr.skyle.escapy.domain.fake.storedGame
import fr.skyle.escapy.domain.model.GameEnd
import fr.skyle.escapy.domain.model.GameMember
import fr.skyle.escapy.domain.model.GameResult
import fr.skyle.escapy.domain.model.GameState
import fr.skyle.escapy.domain.model.GameStatus
import fr.skyle.escapy.domain.model.GameTimer
import fr.skyle.escapy.domain.model.IntroSound
import fr.skyle.escapy.domain.model.StoryCharacter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class WatchGameUseCaseImplTest {

    private val sessionRepository = FakeSessionRepository().apply {
        sessions = flowOf(StoredSession.SignedIn(userId = "player", isAnonymous = true, email = null, hasPassword = false))
    }
    private val gameRepository = FakeGameRepository()

    private val watchGameUseCase = WatchGameUseCaseImpl(
        sessionRepository = sessionRepository,
        gameRepository = gameRepository,
    )

    private val player = StoredMember(userId = "player", username = "Joueuse", avatarId = 8)

    @Test
    fun `a game comes with its players the user among them`() = runTest {
        // Given
        gameRepository.game = flowOf(storedGame(masterId = "master"))
        gameRepository.players = flowOf(listOf(player))

        // When
        val states = watchGameUseCase(gameId = "game").toList()

        // Then
        val state = assertIs<GameState.Available>(states.single())
        assertEquals(expected = false, actual = state.game.isMaster)
        assertEquals(
            expected = listOf(GameMember(userId = "player", username = "Joueuse", avatarId = 8, isCurrentUser = true)),
            actual = state.players,
        )
    }

    @Test
    fun `a game comes with its limit of hints and the hints it sent`() = runTest {
        // Given
        gameRepository.game = flowOf(storedGame(status = "RUNNING").copy(hintLimit = 3, sentHintCount = 2))
        gameRepository.players = flowOf(listOf(player))

        // When
        val game = assertIs<GameState.Available>(watchGameUseCase(gameId = "game").toList().single()).game

        // Then
        assertEquals(expected = 3, actual = game.hintLimit)
        assertEquals(expected = 2, actual = game.sentHintCount)
    }

    @Test
    fun `a game comes with the sound of the intro of its scenario and one of a newer version reads as none`() = runTest {
        // Given
        gameRepository.game = flowOf(storedGame(status = "RUNNING").copy(introSound = "BELLS"), storedGame(status = "RUNNING").copy(introSound = "THUNDER"))
        gameRepository.players = flowOf(listOf(player))

        // When
        val games = watchGameUseCase(gameId = "game").toList().map { state -> assertIs<GameState.Available>(state).game }

        // Then
        assertEquals(expected = listOf(IntroSound.BELLS, null), actual = games.map { game -> game.introSound })
    }

    @Test
    fun `a game comes with the character of its scenario`() = runTest {
        // Given
        gameRepository.game = flowOf(storedGame(character = StoredCharacter(name = "Le Professeur", avatarId = 7)))
        gameRepository.players = flowOf(listOf(player))

        // When
        val state = watchGameUseCase(gameId = "game").first()

        // Then
        assertEquals(expected = StoryCharacter(name = "Le Professeur", avatarId = 7), actual = assertIs<GameState.Available>(state).game.character)
    }

    @Test
    fun `a running game comes with its timer and a finished one with its end`() = runTest {
        // Given
        gameRepository.game = flowOf(
            storedGame(status = "RUNNING", endsAtMs = 5_000_000, addedMinutes = 5),
            storedGame(status = "FINISHED", remainingMs = 0, addedMinutes = 5, result = "TIME_UP", playedMs = 3_900_000),
        )
        gameRepository.players = flowOf(listOf(player))

        // When
        val states = watchGameUseCase(gameId = "game").toList()

        // Then
        val running = assertIs<GameState.Available>(states[0]).game
        assertEquals(expected = GameStatus.RUNNING, actual = running.status)
        assertEquals(
            expected = GameTimer(endsAt = Instant.fromEpochMilliseconds(5_000_000), remaining = null, addedMinutes = 5),
            actual = running.timer,
        )
        assertEquals(expected = null, actual = running.end)
        val finished = assertIs<GameState.Available>(states[1]).game
        assertEquals(expected = GameStatus.FINISHED, actual = finished.status)
        assertEquals(expected = GameEnd(result = GameResult.TIME_UP, played = 65.minutes), actual = finished.end)
    }

    @Test
    fun `a deleted game is the last state whatever the players do`() = runTest {
        // Given
        gameRepository.game = flowOf(storedGame(), null, storedGame())
        gameRepository.players = flow {
            emit(listOf(player))
            throw AccessDeniedException()
        }

        // When
        val states = watchGameUseCase(gameId = "game").toList()

        // Then
        assertIs<GameState.Available>(states.first())
        assertEquals(expected = GameState.Deleted, actual = states.last())
        assertEquals(expected = 1, actual = states.count { state -> state == GameState.Deleted })
    }

    @Test
    fun `a game that can no longer be read tells the user they were excluded`() = runTest {
        // Given
        gameRepository.game = flow {
            emit(storedGame())
            throw AccessDeniedException()
        }
        gameRepository.players = flowOf(listOf(player))

        // When
        val states = watchGameUseCase(gameId = "game").toList()

        // Then
        assertTrue(states.first() is GameState.Available)
        assertEquals(expected = GameState.Excluded, actual = states.last())
    }
}
