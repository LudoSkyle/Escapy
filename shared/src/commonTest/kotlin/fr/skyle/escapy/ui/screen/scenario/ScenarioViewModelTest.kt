package fr.skyle.escapy.ui.screen.scenario

import fr.skyle.escapy.domain.exception.TooManyScenariosException
import fr.skyle.escapy.fake.FakeDeleteScenarioUseCase
import fr.skyle.escapy.fake.FakeSaveScenarioUseCase
import fr.skyle.escapy.fake.FakeWatchScenarioUseCase
import fr.skyle.escapy.fake.scenario
import fr.skyle.escapy.test.MainDispatcherTest
import fr.skyle.escapy.ui.core.error.GameError
import fr.skyle.escapy.ui.screen.scenario.ui.ScenarioViewModel
import fr.skyle.escapy.ui.screen.scenario.ui.ScenarioViewModel.ScenarioEvent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class ScenarioViewModelTest : MainDispatcherTest() {

    private val watchScenarioUseCase = FakeWatchScenarioUseCase()
    private val saveScenarioUseCase = FakeSaveScenarioUseCase()
    private val deleteScenarioUseCase = FakeDeleteScenarioUseCase()

    private val clock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(1_000_000_000L)
    }

    private fun viewModel(scenarioId: String?) =
        ScenarioViewModel(
            scenarioId = scenarioId,
            watchScenarioUseCase = watchScenarioUseCase,
            saveScenarioUseCase = saveScenarioUseCase,
            deleteScenarioUseCase = deleteScenarioUseCase,
            clock = clock,
        )

    @Test
    fun `a new scenario is created once valid and opens again by its id`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = null)
        val canSaveEmpty = viewModel.uiState.value.canSave

        // When
        viewModel.onTitleChanged("Le manoir")
        viewModel.onIntroChanged("Minuit sonne.")
        viewModel.onDurationDecreased()
        viewModel.onSaveClicked()

        // Then
        assertFalse(canSaveEmpty)
        assertEquals(expected = 55, actual = saveScenarioUseCase.drafts.single().durationMinutes)
        assertEquals(expected = ScenarioEvent.Created(scenarioId = "new"), actual = viewModel.event.first())
    }

    @Test
    fun `a scenario fills the form once and shows its missions as they change`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = "manor")

        // When
        watchScenarioUseCase.scenario.emit(scenario(id = "manor", missionIds = listOf("safe")))
        viewModel.onTitleChanged("Le manoir hanté")
        watchScenarioUseCase.scenario.emit(scenario(id = "manor", missionIds = listOf("safe", "word")))
        viewModel.onSaveClicked()

        // Then
        assertEquals(expected = "Le manoir hanté", actual = viewModel.uiState.value.title)
        assertEquals(expected = listOf("safe", "word"), actual = viewModel.uiState.value.missions.map { mission -> mission.id })
        assertEquals(expected = ScenarioEvent.Saved, actual = viewModel.event.first())
    }

    @Test
    fun `a refusal is told and a scenario gone shows missing`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = "manor")
        watchScenarioUseCase.scenario.emit(scenario(id = "manor"))
        saveScenarioUseCase.failure = TooManyScenariosException()

        // When
        viewModel.onSaveClicked()
        val refusal = viewModel.event.first()
        watchScenarioUseCase.scenario.emit(null)

        // Then
        assertEquals(expected = ScenarioEvent.ShowError(error = GameError.TOO_MANY_SCENARIOS), actual = refusal)
        assertTrue(viewModel.uiState.value.isMissing)
    }

    @Test
    fun `a scenario deleted closes the screen`() = runTest {
        // Given
        val viewModel = viewModel(scenarioId = "manor")

        // When
        viewModel.onDeleteConfirmed()

        // Then
        assertEquals(expected = listOf("manor"), actual = deleteScenarioUseCase.calls)
        assertEquals(expected = ScenarioEvent.Closed, actual = viewModel.event.first())
    }
}
