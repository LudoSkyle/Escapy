package fr.skyle.escapy.ui.screen.creategame

import fr.skyle.escapy.domain.exception.InvalidGameTitleException
import fr.skyle.escapy.domain.exception.TooManyGamesException
import fr.skyle.escapy.fake.FakeCreateGameUseCase
import fr.skyle.escapy.test.MainDispatcherTest
import fr.skyle.escapy.fake.FakeWatchScenarioUseCase
import fr.skyle.escapy.fake.scenario
import fr.skyle.escapy.ui.core.error.GameError
import fr.skyle.escapy.ui.screen.creategame.ui.CreateGameViewModel
import fr.skyle.escapy.ui.screen.creategame.ui.CreateGameViewModel.CreateGameEvent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.assertNull

class CreateGameViewModelTest : MainDispatcherTest() {

    private val createGameUseCase = FakeCreateGameUseCase()

    private val watchScenarioUseCase = FakeWatchScenarioUseCase()

    private val viewModel = CreateGameViewModel(
        scenarioId = null,
        createGameUseCase = createGameUseCase,
        watchScenarioUseCase = watchScenarioUseCase,
    )

    @Test
    fun `a game is created with the duration and the maximum chosen then opens`() = runTest {
        // Given
        viewModel.onDurationIncreased()
        viewModel.onMaxPlayersIncreased()
        viewModel.onMaxPlayersIncreased()

        // When
        viewModel.onCreateClicked(title = "Le manoir")

        // Then
        assertEquals(expected = listOf("Le manoir:65:3"), actual = createGameUseCase.calls)
        assertEquals(expected = CreateGameEvent.Created(gameId = "game"), actual = viewModel.event.first())
    }

    @Test
    fun `the duration stays between 15 minutes and 3 hours by steps of 5`() = runTest {
        // When
        repeat(times = 20) { viewModel.onDurationDecreased() }
        val shortest = viewModel.uiState.value
        repeat(times = 50) { viewModel.onDurationIncreased() }
        val longest = viewModel.uiState.value

        // Then
        assertEquals(expected = 15, actual = shortest.durationMinutes)
        assertFalse(shortest.canShorten)
        assertEquals(expected = 180, actual = longest.durationMinutes)
        assertFalse(longest.canLengthen)
    }

    @Test
    fun `the maximum goes from none to 2 then up to 20 and back to none`() = runTest {
        // Given
        val none = viewModel.uiState.value.maxPlayers

        // When
        viewModel.onMaxPlayersIncreased()
        val lowest = viewModel.uiState.value.maxPlayers
        repeat(times = 30) { viewModel.onMaxPlayersIncreased() }
        val highest = viewModel.uiState.value
        repeat(times = 30) { viewModel.onMaxPlayersDecreased() }

        // Then
        assertNull(none)
        assertEquals(expected = 2, actual = lowest)
        assertEquals(expected = 20, actual = highest.maxPlayers)
        assertFalse(highest.canRaiseMaxPlayers)
        assertNull(viewModel.uiState.value.maxPlayers)
        assertFalse(viewModel.uiState.value.canLowerMaxPlayers)
    }

    @Test
    fun `a title refused by the server is told under the field until it changes`() = runTest {
        // Given
        createGameUseCase.failure = InvalidGameTitleException()

        // When
        viewModel.onCreateClicked(title = "Le manoir".repeat(n = 5))
        val error = viewModel.uiState.value.titleError
        viewModel.onTitleEdited()

        // Then
        assertEquals(expected = GameError.INVALID_GAME_TITLE, actual = error)
        assertNull(viewModel.uiState.value.titleError)
    }

    @Test
    fun `a title too short is told under the field and sends nothing`() = runTest {
        // When
        viewModel.onCreateClicked(title = " Ab ")

        // Then
        assertEquals(expected = GameError.INVALID_GAME_TITLE, actual = viewModel.uiState.value.titleError)
        assertEquals(expected = emptyList(), actual = createGameUseCase.calls)
    }

    @Test
    fun `a sixth game is told in a message`() = runTest {
        // Given
        createGameUseCase.failure = TooManyGamesException()

        // When
        viewModel.onCreateClicked(title = "Le manoir")

        // Then
        assertEquals(expected = CreateGameEvent.ShowError(error = GameError.TOO_MANY_GAMES), actual = viewModel.event.first())
    }

    @Test
    fun `a game from a scenario offers its title and duration once and is created from it`() = runTest {
        // Given
        val fromScenario = CreateGameViewModel(scenarioId = "manor", createGameUseCase = createGameUseCase, watchScenarioUseCase = watchScenarioUseCase)
        watchScenarioUseCase.scenario.emit(scenario(id = "manor"))
        val suggested = fromScenario.event.first()
        fromScenario.onDurationIncreased()
        watchScenarioUseCase.scenario.emit(scenario(id = "manor"))

        // When
        fromScenario.onCreateClicked(title = "Le manoir")

        // Then
        assertEquals(expected = CreateGameEvent.TitleSuggested(title = "Le manoir"), actual = suggested)
        assertEquals(expected = "Le manoir", actual = fromScenario.uiState.value.scenarioTitle)
        assertEquals(expected = listOf("Le manoir:50:null:manor"), actual = createGameUseCase.calls)
    }

    @Test
    fun `a game from a scenario offers its limit of hints which the user changes`() = runTest {
        // Given
        val fromScenario = CreateGameViewModel(scenarioId = "manor", createGameUseCase = createGameUseCase, watchScenarioUseCase = watchScenarioUseCase)
        watchScenarioUseCase.scenario.emit(scenario(id = "manor").copy(hintLimit = 3))
        fromScenario.event.first()

        // When
        fromScenario.onHintLimitIncreased()
        fromScenario.onCreateClicked(title = "Le manoir")

        // Then
        assertEquals(expected = listOf("Le manoir:45:null:hints=4:manor"), actual = createGameUseCase.calls)
    }

    @Test
    fun `a scenario gone is told and no game is created from it`() = runTest {
        // Given
        val fromScenario = CreateGameViewModel(scenarioId = "gone", createGameUseCase = createGameUseCase, watchScenarioUseCase = watchScenarioUseCase)

        // When
        watchScenarioUseCase.scenario.emit(null)

        // Then
        assertTrue(fromScenario.uiState.value.isScenarioMissing)
    }

    @Test
    fun `creating from a scenario gone tells it again and sends nothing`() = runTest {
        // Given
        val fromScenario = CreateGameViewModel(scenarioId = "gone", createGameUseCase = createGameUseCase, watchScenarioUseCase = watchScenarioUseCase)
        watchScenarioUseCase.scenario.emit(null)

        // When
        fromScenario.onCreateClicked(title = "Le manoir")

        // Then
        assertEquals(expected = CreateGameEvent.ShowError(error = GameError.SCENARIO_NOT_FOUND), actual = fromScenario.event.first())
        assertEquals(expected = emptyList(), actual = createGameUseCase.calls)
    }
}
