package fr.skyle.escapy.ui.screen.scenarios

import fr.skyle.escapy.domain.exception.ScenarioArchiveTooNewException
import fr.skyle.escapy.domain.model.ImportedScenario
import fr.skyle.escapy.domain.model.KeptScenarios
import fr.skyle.escapy.domain.model.ScenarioLimits
import fr.skyle.escapy.fake.FakeImportScenarioUseCase
import fr.skyle.escapy.fake.FakeWatchScenariosUseCase
import fr.skyle.escapy.fake.scenario
import fr.skyle.escapy.test.MainDispatcherTest
import fr.skyle.escapy.ui.screen.scenarios.ui.ScenariosViewModel
import fr.skyle.escapy.ui.core.error.GameError
import fr.skyle.escapy.ui.core.scenario.hoursLeft
import fr.skyle.escapy.ui.screen.scenarios.ui.ScenariosViewModel.ScenarioItem
import fr.skyle.escapy.ui.screen.scenarios.ui.ScenariosViewModel.ScenariosEvent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

class ScenariosViewModelTest : MainDispatcherTest() {

    private val watchScenariosUseCase = FakeWatchScenariosUseCase()
    private val importScenarioUseCase = FakeImportScenarioUseCase()

    private val clock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(NOW_MS)
    }

    @Test
    fun `each scenario shows its missions and the hours it is still kept rounded up`() = runTest {
        // Given
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()

        // When: 30 h 10 min, then 20 min left
        watchScenariosUseCase.kept.emit(
            KeptScenarios(
                scenarios = listOf(
                    scenario(id = "long", expiresAtMs = NOW_MS + (30 * 60 + 10) * 60_000L, missionIds = listOf("a", "b")),
                    scenario(id = "soon", expiresAtMs = NOW_MS + 20 * 60_000L),
                    scenario(id = "premium", expiresAtMs = ScenarioLimits.KEPT_WHILE_PREMIUM.toEpochMilliseconds()),
                ),
                isPremium = true,
            ),
        )

        // Then
        assertEquals(
            expected = listOf(
                ScenarioItem(id = "long", title = "Le manoir", missionCount = 2, hoursLeft = 31),
                ScenarioItem(id = "soon", title = "Le manoir", missionCount = 1, hoursLeft = 0),
                ScenarioItem(
                    id = "premium",
                    title = "Le manoir",
                    missionCount = 1,
                    hoursLeft = hoursLeft(expiresAt = ScenarioLimits.KEPT_WHILE_PREMIUM, now = clock.now()),
                    isKeptWhilePremium = true,
                ),
            ),
            actual = viewModel.uiState.value.scenarios,
        )
    }

    @Test
    fun `the places the scenarios take are shown and a full list or one over the limit says so`() = runTest {
        // Given
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        val places = List(ScenarioLimits.FREE) { index -> scenario(id = "s$index", expiresAtMs = NOW_MS + 60 * 60_000L) }

        // When
        watchScenariosUseCase.kept.emit(KeptScenarios(scenarios = places.drop(1), isPremium = false))
        val roomLeft = viewModel.uiState.value
        watchScenariosUseCase.kept.emit(KeptScenarios(scenarios = places, isPremium = false))
        val full = viewModel.uiState.value
        watchScenariosUseCase.kept.emit(KeptScenarios(scenarios = places + scenario(id = "more", expiresAtMs = NOW_MS + 1), isPremium = false))
        val over = viewModel.uiState.value

        // Then
        assertEquals(expected = ScenarioLimits.FREE, actual = roomLeft.limit)
        assertEquals(expected = listOf(false, true, true), actual = listOf(roomLeft, full, over).map { state -> state.isFull })
        assertEquals(expected = listOf(false, false, true), actual = listOf(roomLeft, full, over).map { state -> state.isOverLimit })
    }

    @Test
    fun `with room left a new scenario and an import open`() = runTest {
        // Given
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        watchScenariosUseCase.kept.emit(KeptScenarios(scenarios = emptyList(), isPremium = false))

        // When
        viewModel.onNewScenarioClicked()
        val newScenario = viewModel.event.first()
        viewModel.onImportClicked()
        val import = viewModel.event.first()

        // Then
        assertEquals(expected = ScenariosEvent.OpenNewScenario, actual = newScenario)
        assertEquals(expected = ScenariosEvent.PickArchive, actual = import)
    }

    @Test
    fun `at the limit a free user is shown the premium and a premium user is told why`() = runTest {
        // Given
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        val free = List(ScenarioLimits.FREE) { index -> scenario(id = "s$index", expiresAtMs = NOW_MS + 60 * 60_000L) }
        val premium = List(ScenarioLimits.PREMIUM) { index -> scenario(id = "s$index", expiresAtMs = NOW_MS + 60 * 60_000L) }

        // When
        watchScenariosUseCase.kept.emit(KeptScenarios(scenarios = free, isPremium = false))
        viewModel.onNewScenarioClicked()
        val toFree = viewModel.event.first()
        watchScenariosUseCase.kept.emit(KeptScenarios(scenarios = premium, isPremium = true))
        viewModel.onImportClicked()
        val toPremium = viewModel.event.first()

        // Then
        assertEquals(expected = ScenariosEvent.OpenPremium, actual = toFree)
        assertEquals(expected = ScenariosEvent.ShowError(error = GameError.TOO_MANY_SCENARIOS), actual = toPremium)
    }

    @Test
    fun `an archive picked is imported and opens and a refusal is told`() = runTest {
        // Given
        val viewModel = viewModel()
        importScenarioUseCase.imported = ImportedScenario(scenarioId = "imported", droppedImageCount = 2)

        // When
        viewModel.onArchivePicked(archive = byteArrayOf(1, 2, 3))
        val imported = viewModel.event.first()
        importScenarioUseCase.failure = ScenarioArchiveTooNewException()
        viewModel.onArchivePicked(archive = byteArrayOf(1))
        val refused = viewModel.event.first()
        viewModel.onArchiveUnreadable()
        val unreadable = viewModel.event.first()

        // Then
        assertEquals(expected = ScenariosEvent.Imported(scenarioId = "imported", hasDroppedImages = true), actual = imported)
        assertEquals(expected = ScenariosEvent.ShowError(error = GameError.SCENARIO_ARCHIVE_TOO_NEW), actual = refused)
        assertEquals(expected = ScenariosEvent.ShowError(error = GameError.ARCHIVE_UNREADABLE), actual = unreadable)
        assertEquals(expected = listOf("3", "1"), actual = importScenarioUseCase.calls)
        assertEquals(expected = false, actual = viewModel.uiState.value.isImporting)
    }

    private fun viewModel() =
        ScenariosViewModel(watchScenariosUseCase = watchScenariosUseCase, importScenarioUseCase = importScenarioUseCase, clock = clock)

    private companion object {
        const val NOW_MS = 1_000_000_000L
    }
}
